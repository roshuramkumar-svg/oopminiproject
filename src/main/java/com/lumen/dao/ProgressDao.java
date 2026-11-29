package com.lumen.dao;

import com.lumen.exception.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class ProgressDao {
    private final Database database;

    public ProgressDao(Database database) {
        this.database = database;
    }

    public void recordBoosterUse(String accountId, String boosterId) {
        String sql = "INSERT INTO booster_uses(id,account_id,booster_id,used_at) VALUES(?,?,?,?)";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, UUID.randomUUID().toString());
            statement.setString(2, accountId);
            statement.setString(3, boosterId);
            statement.setString(4, java.time.LocalDateTime.now().toString());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to record booster use", e);
        }
    }

    public int boosterUsesToday(String accountId, String boosterId) {
        String sql = "SELECT COUNT(*) FROM booster_uses WHERE account_id=? AND booster_id=? AND used_at>=?";
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, accountId);
            statement.setString(2, boosterId);
            statement.setString(3, LocalDate.now().toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to read booster history", e);
        }
    }

    public int totalBoosterUses(String accountId, String boosterId) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM booster_uses WHERE account_id=? AND booster_id=?")) {
            statement.setString(1, accountId);
            statement.setString(2, boosterId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Unable to read booster history", e);
        }
    }

    public Map<String, String> earnedBadges(String accountId) {
        Map<String, String> earned = new LinkedHashMap<>();
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT badge_id,earned_at FROM earned_badges WHERE account_id=?")) {
            statement.setString(1, accountId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) earned.put(result.getString(1), result.getString(2));
            }
            return earned;
        } catch (SQLException e) {
            throw new DatabaseException("Unable to read earned badges", e);
        }
    }

    public void awardBadge(String accountId, String badgeId) {
        try (Connection connection = database.connection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT OR IGNORE INTO earned_badges(account_id,badge_id,earned_at) VALUES(?,?,?)")) {
            statement.setString(1, accountId);
            statement.setString(2, badgeId);
            statement.setString(3, java.time.Instant.now().toString());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Unable to award badge", e);
        }
    }
}
