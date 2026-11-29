package com.lumen.dao;
import com.lumen.exception.DatabaseException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
public final class Database {
    private final String url;
    public Database(Path file) {
        try {
            Path parent = file.toAbsolutePath().getParent(); if (parent != null) Files.createDirectories(parent);
            url = "jdbc:sqlite:" + file.toAbsolutePath(); initialize();
        } catch (IOException | SQLException e) { throw new DatabaseException("Unable to initialize the planner database", e); }
    }
    public Database(String jdbcUrl) {
        url = jdbcUrl;
        try { initialize(); } catch (SQLException | IOException e) { throw new DatabaseException("Unable to initialize the planner database", e); }
    }
    public Connection connection() throws SQLException { Connection c = DriverManager.getConnection(url); try (Statement s = c.createStatement()) { s.execute("PRAGMA foreign_keys = ON"); } return c; }
    private void initialize() throws SQLException, IOException {
        try (Connection c = connection(); InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            if (in == null) throw new IOException("schema.sql is missing");
            String schema = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Statement st = c.createStatement()) {
                for (String sql : schema.split(";")) if (!sql.isBlank()) st.execute(sql);
                if (!hasColumn(c, "planner_items", "owner_id")) {
                    st.execute("ALTER TABLE planner_items ADD COLUMN owner_id TEXT REFERENCES accounts(id) ON DELETE CASCADE");
                }
                st.execute("CREATE INDEX IF NOT EXISTS idx_planner_items_owner ON planner_items(owner_id)");
                st.executeUpdate("INSERT OR IGNORE INTO schema_version(version, applied_at) VALUES (1, datetime('now'))");
                st.executeUpdate("INSERT OR IGNORE INTO schema_version(version, applied_at) VALUES (2, datetime('now'))");
                st.executeUpdate("INSERT OR IGNORE INTO schema_version(version, applied_at) VALUES (3, datetime('now'))");
            }
        }
    }
    private boolean hasColumn(Connection connection, String table, String column) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (columns.next()) if (column.equalsIgnoreCase(columns.getString("name"))) return true;
            return false;
        }
    }
}
