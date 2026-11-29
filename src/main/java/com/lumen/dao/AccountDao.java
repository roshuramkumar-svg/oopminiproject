package com.lumen.dao;

import com.lumen.auth.Account;
import com.lumen.exception.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public final class AccountDao {
    public record Credentials(Account account, String passwordHash) {}
    public record ResetChallenge(String codeHash, long expiresAt, int attempts) {}

    private final Database database;

    public AccountDao(Database database) {
        this.database = database;
    }

    public Account register(String email, String displayName, String passwordHash,
                            String tokenHash, long expiresAt) {
        try (Connection connection = database.connection()) {
            connection.setAutoCommit(false);
            try {
                boolean firstAccount;
                try (PreparedStatement count = connection.prepareStatement("SELECT COUNT(*) FROM accounts");
                     ResultSet result = count.executeQuery()) {
                    firstAccount = result.next() && result.getInt(1) == 0;
                }

                Account account = new Account(java.util.UUID.randomUUID().toString(), email, displayName);
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO accounts(id,email,display_name,password_hash,created_at) VALUES(?,?,?,?,?)")) {
                    insert.setString(1, account.id());
                    insert.setString(2, email);
                    insert.setString(3, displayName);
                    insert.setString(4, passwordHash);
                    insert.setString(5, java.time.Instant.now().toString());
                    insert.executeUpdate();
                }
                if (firstAccount) {
                    try (PreparedStatement claim = connection.prepareStatement(
                            "UPDATE planner_items SET owner_id=? WHERE owner_id IS NULL")) {
                        claim.setString(1, account.id());
                        claim.executeUpdate();
                    }
                }
                insertSession(connection, account.id(), tokenHash, expiresAt);
                connection.commit();
                return account;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if (isUniqueConstraint(e)) throw new IllegalArgumentException("An account with that email already exists.", e);
            throw new DatabaseException("Unable to create account", e);
        }
    }

    public Optional<Credentials> findCredentials(String email) {
        String sql = "SELECT id,email,display_name,password_hash FROM accounts WHERE email=?";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return Optional.empty();
                Account account = new Account(result.getString("id"), result.getString("email"),
                        result.getString("display_name"));
                return Optional.of(new Credentials(account, result.getString("password_hash")));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to look up account", e);
        }
    }

    public boolean issuePasswordResetCode(String accountId, String codeHash, long now, long expiresAt) {
        try (Connection connection = database.connection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement query = connection.prepareStatement(
                        "SELECT requested_at FROM password_reset_codes WHERE account_id=?")) {
                    query.setString(1, accountId);
                    try (ResultSet result = query.executeQuery()) {
                        if (result.next() && now - result.getLong(1) < 60_000) {
                            connection.rollback();
                            return false;
                        }
                    }
                }
                String sql = "INSERT INTO password_reset_codes(account_id,code_hash,expires_at,attempts,requested_at) "
                        + "VALUES(?,?,?,0,?) ON CONFLICT(account_id) DO UPDATE SET "
                        + "code_hash=excluded.code_hash,expires_at=excluded.expires_at,attempts=0,"
                        + "requested_at=excluded.requested_at";
                try (PreparedStatement upsert = connection.prepareStatement(sql)) {
                    upsert.setString(1, accountId);
                    upsert.setString(2, codeHash);
                    upsert.setLong(3, expiresAt);
                    upsert.setLong(4, now);
                    upsert.executeUpdate();
                }
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to create password reset code", e);
        }
    }

    public Optional<ResetChallenge> findPasswordResetCode(String accountId) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT code_hash,expires_at,attempts FROM password_reset_codes WHERE account_id=?")) {
            statement.setString(1, accountId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(new ResetChallenge(result.getString(1),
                        result.getLong(2), result.getInt(3))) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to read password reset code", e);
        }
    }

    public void incrementResetAttempts(String accountId, String codeHash, long now) {
        String sql = "UPDATE password_reset_codes SET attempts=attempts+1 "
                + "WHERE account_id=? AND code_hash=? AND expires_at>? AND attempts<5";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, accountId);
            statement.setString(2, codeHash);
            statement.setLong(3, now);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to update password reset attempt", e);
        }
    }

    public boolean completePasswordReset(String accountId, String codeHash, String passwordHash, long now) {
        try (Connection connection = database.connection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE accounts SET password_hash=? WHERE id=?")) {
                    update.setString(1, passwordHash);
                    update.setString(2, accountId);
                    if (update.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }
                try (PreparedStatement consume = connection.prepareStatement(
                        "DELETE FROM password_reset_codes WHERE account_id=? AND code_hash=? "
                                + "AND expires_at>? AND attempts<5")) {
                    consume.setString(1, accountId);
                    consume.setString(2, codeHash);
                    consume.setLong(3, now);
                    if (consume.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }
                try (PreparedStatement sessions = connection.prepareStatement(
                        "DELETE FROM auth_sessions WHERE account_id=?")) {
                    sessions.setString(1, accountId);
                    sessions.executeUpdate();
                }
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to reset account password", e);
        }
    }

    public void deletePasswordResetCode(String accountId, String codeHash) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM password_reset_codes WHERE account_id=? AND code_hash=?")) {
            statement.setString(1, accountId);
            statement.setString(2, codeHash);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to remove password reset code", e);
        }
    }

    public void createSession(String accountId, String tokenHash, long expiresAt) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO auth_sessions(token_hash,account_id,expires_at) VALUES(?,?,?)")) {
            insertSession(statement, accountId, tokenHash, expiresAt);
        } catch (SQLException e) {
            throw new DatabaseException("Unable to create session", e);
        }
    }

    public Optional<Account> findSessionAccount(String tokenHash, long now) {
        String sql = "SELECT a.id,a.email,a.display_name FROM auth_sessions s "
                + "JOIN accounts a ON a.id=s.account_id WHERE s.token_hash=? AND s.expires_at>?";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tokenHash);
            statement.setLong(2, now);
            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                        ? Optional.of(new Account(result.getString("id"), result.getString("email"),
                        result.getString("display_name")))
                        : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to validate session", e);
        }
    }

    public void deleteSession(String tokenHash) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM auth_sessions WHERE token_hash=?")) {
            statement.setString(1, tokenHash);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to end session", e);
        }
    }

    public void removeExpiredSessions(long now) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM auth_sessions WHERE expires_at<=?")) {
            statement.setLong(1, now);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to clean expired sessions", e);
        }
    }

    private static void insertSession(Connection connection, String accountId, String tokenHash,
                                      long expiresAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO auth_sessions(token_hash,account_id,expires_at) VALUES(?,?,?)")) {
            insertSession(statement, accountId, tokenHash, expiresAt);
        }
    }

    private static void insertSession(PreparedStatement statement, String accountId, String tokenHash,
                                      long expiresAt) throws SQLException {
        statement.setString(1, tokenHash);
        statement.setString(2, accountId);
        statement.setLong(3, expiresAt);
        statement.executeUpdate();
    }

    private static boolean isUniqueConstraint(SQLException exception) {
        return exception.getErrorCode() == 19 || (exception.getMessage() != null
                && exception.getMessage().toLowerCase(java.util.Locale.ROOT).contains("unique"));
    }
}
