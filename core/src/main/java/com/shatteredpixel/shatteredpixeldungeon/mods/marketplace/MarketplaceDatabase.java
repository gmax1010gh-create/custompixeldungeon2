/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.mods.marketplace;

import java.sql.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * SQLite database wrapper for the mod marketplace.
 *
 * Manages:
 * - Mod metadata and files
 * - User accounts and API keys
 * - Ratings and reviews
 * - Download statistics
 * - Search and filtering
 *
 * Features:
 * - Connection pooling
 * - Prepared statements (SQL injection prevention)
 * - Transaction support
 * - Automatic schema creation
 */
public class MarketplaceDatabase {

    private static final Logger LOGGER = Logger.getLogger(MarketplaceDatabase.class.getName());

    private static final int POOL_SIZE = 5;

    private final String databasePath;
    private final List<Connection> connectionPool;
    private final Object poolLock = new Object();

    /**
     * Constructs a new marketplace database.
     *
     * @param databasePath Path to SQLite database file
     */
    public MarketplaceDatabase(String databasePath) throws SQLException {
        this.databasePath = databasePath;
        this.connectionPool = new ArrayList<>(POOL_SIZE);

        // Initialize connection pool
        for (int i = 0; i < POOL_SIZE; i++) {
            connectionPool.add(createConnection());
        }

        // Create schema if needed
        createSchema();

        LOGGER.info("Database initialized: " + databasePath);
    }

    /**
     * Creates a new database connection.
     */
    private Connection createConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found", e);
        }

        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
        conn.setAutoCommit(true);

        return conn;
    }

    /**
     * Gets a connection from the pool.
     */
    private Connection getConnection() throws SQLException {
        synchronized (poolLock) {
            if (connectionPool.isEmpty()) {
                // Create new connection if pool is empty
                return createConnection();
            }
            return connectionPool.remove(0);
        }
    }

    /**
     * Returns a connection to the pool.
     */
    private void releaseConnection(Connection conn) {
        if (conn != null) {
            synchronized (poolLock) {
                if (connectionPool.size() < POOL_SIZE) {
                    connectionPool.add(conn);
                } else {
                    try {
                        conn.close();
                    } catch (SQLException e) {
                        LOGGER.log(Level.WARNING, "Failed to close connection", e);
                    }
                }
            }
        }
    }

    /**
     * Creates database schema.
     */
    private void createSchema() throws SQLException {
        Connection conn = getConnection();

        try {
            Statement stmt = conn.createStatement();

            // Mods table
            stmt.execute(
                "CREATE TABLE IF NOT EXISTS mods (" +
                "  id TEXT PRIMARY KEY," +
                "  name TEXT NOT NULL," +
                "  author_id TEXT NOT NULL," +
                "  version TEXT NOT NULL," +
                "  description TEXT," +
                "  category TEXT," +
                "  file_path TEXT," +
                "  downloads INTEGER DEFAULT 0," +
                "  rating REAL DEFAULT 0.0," +
                "  rating_count INTEGER DEFAULT 0," +
                "  created_at INTEGER NOT NULL," +
                "  updated_at INTEGER NOT NULL" +
                ")"
            );

            // Ratings table
            stmt.execute(
                "CREATE TABLE IF NOT EXISTS ratings (" +
                "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  mod_id TEXT NOT NULL," +
                "  user_id TEXT NOT NULL," +
                "  score INTEGER NOT NULL," +
                "  review TEXT," +
                "  date INTEGER NOT NULL," +
                "  FOREIGN KEY (mod_id) REFERENCES mods(id) ON DELETE CASCADE," +
                "  UNIQUE(mod_id, user_id)" +
                ")"
            );

            // Users table
            stmt.execute(
                "CREATE TABLE IF NOT EXISTS users (" +
                "  id TEXT PRIMARY KEY," +
                "  username TEXT UNIQUE NOT NULL," +
                "  email TEXT," +
                "  api_key TEXT UNIQUE," +
                "  admin INTEGER DEFAULT 0," +
                "  created_at INTEGER NOT NULL" +
                ")"
            );

            // Downloads table
            stmt.execute(
                "CREATE TABLE IF NOT EXISTS downloads (" +
                "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  mod_id TEXT NOT NULL," +
                "  version TEXT," +
                "  timestamp INTEGER NOT NULL," +
                "  FOREIGN KEY (mod_id) REFERENCES mods(id) ON DELETE CASCADE" +
                ")"
            );

            // Create indexes
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_mods_category ON mods(category)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_mods_downloads ON mods(downloads DESC)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_mods_rating ON mods(rating DESC)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_ratings_mod ON ratings(mod_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_downloads_mod ON downloads(mod_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_downloads_timestamp ON downloads(timestamp)");

            stmt.close();

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Adds a new mod to the database.
     */
    public void addMod(String id, String name, String authorId, String version,
                       String description, String category, String filePath) throws SQLException {
        Connection conn = getConnection();

        try {
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO mods (id, name, author_id, version, description, category, file_path, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
            );

            long now = System.currentTimeMillis();

            stmt.setString(1, id);
            stmt.setString(2, name);
            stmt.setString(3, authorId);
            stmt.setString(4, version);
            stmt.setString(5, description);
            stmt.setString(6, category);
            stmt.setString(7, filePath);
            stmt.setLong(8, now);
            stmt.setLong(9, now);

            stmt.executeUpdate();
            stmt.close();

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Updates an existing mod.
     */
    public void updateMod(String id, String version, String description, String filePath) throws SQLException {
        Connection conn = getConnection();

        try {
            PreparedStatement stmt = conn.prepareStatement(
                "UPDATE mods SET version = ?, description = ?, file_path = ?, updated_at = ? WHERE id = ?"
            );

            stmt.setString(1, version);
            stmt.setString(2, description);
            stmt.setString(3, filePath);
            stmt.setLong(4, System.currentTimeMillis());
            stmt.setString(5, id);

            stmt.executeUpdate();
            stmt.close();

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Gets a mod by ID.
     */
    public Map<String, Object> getMod(String id) throws SQLException {
        Connection conn = getConnection();

        try {
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT m.*, u.username as author FROM mods m " +
                "LEFT JOIN users u ON m.author_id = u.id " +
                "WHERE m.id = ?"
            );

            stmt.setString(1, id);
            ResultSet rs = stmt.executeQuery();

            Map<String, Object> mod = null;

            if (rs.next()) {
                mod = resultSetToModMap(rs);
            }

            rs.close();
            stmt.close();

            return mod;

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Deletes a mod.
     */
    public void deleteMod(String id) throws SQLException {
        Connection conn = getConnection();

        try {
            PreparedStatement stmt = conn.prepareStatement("DELETE FROM mods WHERE id = ?");
            stmt.setString(1, id);
            stmt.executeUpdate();
            stmt.close();

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Lists mods with pagination and filtering.
     */
    public List<Map<String, Object>> listMods(int limit, int offset, String category, String sortBy) throws SQLException {
        Connection conn = getConnection();

        try {
            StringBuilder sql = new StringBuilder(
                "SELECT m.*, u.username as author FROM mods m " +
                "LEFT JOIN users u ON m.author_id = u.id "
            );

            if (category != null && !category.isEmpty()) {
                sql.append("WHERE m.category = ? ");
            }

            // Validate and apply sorting
            switch (sortBy) {
                case "downloads":
                    sql.append("ORDER BY m.downloads DESC ");
                    break;
                case "rating":
                    sql.append("ORDER BY m.rating DESC ");
                    break;
                case "newest":
                    sql.append("ORDER BY m.created_at DESC ");
                    break;
                case "updated":
                    sql.append("ORDER BY m.updated_at DESC ");
                    break;
                default:
                    sql.append("ORDER BY m.downloads DESC ");
            }

            sql.append("LIMIT ? OFFSET ?");

            PreparedStatement stmt = conn.prepareStatement(sql.toString());

            int paramIndex = 1;
            if (category != null && !category.isEmpty()) {
                stmt.setString(paramIndex++, category);
            }
            stmt.setInt(paramIndex++, limit);
            stmt.setInt(paramIndex, offset);

            ResultSet rs = stmt.executeQuery();

            List<Map<String, Object>> mods = new ArrayList<>();
            while (rs.next()) {
                mods.add(resultSetToModMap(rs));
            }

            rs.close();
            stmt.close();

            return mods;

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Counts total mods (with optional category filter).
     */
    public int countMods(String category) throws SQLException {
        Connection conn = getConnection();

        try {
            String sql = category != null && !category.isEmpty()
                ? "SELECT COUNT(*) FROM mods WHERE category = ?"
                : "SELECT COUNT(*) FROM mods";

            PreparedStatement stmt = conn.prepareStatement(sql);

            if (category != null && !category.isEmpty()) {
                stmt.setString(1, category);
            }

            ResultSet rs = stmt.executeQuery();
            int count = rs.next() ? rs.getInt(1) : 0;

            rs.close();
            stmt.close();

            return count;

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Searches mods by query string.
     */
    public List<Map<String, Object>> searchMods(String query, String category, int limit, int offset) throws SQLException {
        Connection conn = getConnection();

        try {
            StringBuilder sql = new StringBuilder(
                "SELECT m.*, u.username as author FROM mods m " +
                "LEFT JOIN users u ON m.author_id = u.id " +
                "WHERE (m.name LIKE ? OR m.description LIKE ? OR u.username LIKE ?) "
            );

            if (category != null && !category.isEmpty()) {
                sql.append("AND m.category = ? ");
            }

            sql.append("ORDER BY m.downloads DESC LIMIT ? OFFSET ?");

            PreparedStatement stmt = conn.prepareStatement(sql.toString());

            String searchPattern = "%" + query + "%";
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);
            stmt.setString(3, searchPattern);

            int paramIndex = 4;
            if (category != null && !category.isEmpty()) {
                stmt.setString(paramIndex++, category);
            }
            stmt.setInt(paramIndex++, limit);
            stmt.setInt(paramIndex, offset);

            ResultSet rs = stmt.executeQuery();

            List<Map<String, Object>> mods = new ArrayList<>();
            while (rs.next()) {
                mods.add(resultSetToModMap(rs));
            }

            rs.close();
            stmt.close();

            return mods;

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Adds a rating for a mod.
     */
    public void addRating(String modId, String userId, int score, String review) throws SQLException {
        Connection conn = getConnection();

        try {
            conn.setAutoCommit(false);

            // Insert or replace rating
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT OR REPLACE INTO ratings (mod_id, user_id, score, review, date) VALUES (?, ?, ?, ?, ?)"
            );

            stmt.setString(1, modId);
            stmt.setString(2, userId);
            stmt.setInt(3, score);
            stmt.setString(4, review);
            stmt.setLong(5, System.currentTimeMillis());

            stmt.executeUpdate();
            stmt.close();

            // Update mod's average rating
            updateModRating(conn, modId);

            conn.commit();
            conn.setAutoCommit(true);

        } catch (SQLException e) {
            conn.rollback();
            conn.setAutoCommit(true);
            throw e;
        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Gets all ratings for a mod.
     */
    public List<Map<String, Object>> getRatings(String modId) throws SQLException {
        Connection conn = getConnection();

        try {
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT * FROM ratings WHERE mod_id = ? ORDER BY date DESC"
            );

            stmt.setString(1, modId);
            ResultSet rs = stmt.executeQuery();

            List<Map<String, Object>> ratings = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> rating = new HashMap<>();
                rating.put("userId", rs.getString("user_id"));
                rating.put("score", rs.getInt("score"));
                rating.put("review", rs.getString("review"));
                rating.put("date", rs.getLong("date"));
                ratings.add(rating);
            }

            rs.close();
            stmt.close();

            return ratings;

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Updates a mod's average rating.
     */
    private void updateModRating(Connection conn, String modId) throws SQLException {
        PreparedStatement stmt = conn.prepareStatement(
            "UPDATE mods SET rating = (" +
            "  SELECT AVG(score) FROM ratings WHERE mod_id = ?" +
            "), rating_count = (" +
            "  SELECT COUNT(*) FROM ratings WHERE mod_id = ?" +
            ") WHERE id = ?"
        );

        stmt.setString(1, modId);
        stmt.setString(2, modId);
        stmt.setString(3, modId);

        stmt.executeUpdate();
        stmt.close();
    }

    /**
     * Records a mod download.
     */
    public void recordDownload(String modId, String version) throws SQLException {
        Connection conn = getConnection();

        try {
            conn.setAutoCommit(false);

            // Insert download record
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO downloads (mod_id, version, timestamp) VALUES (?, ?, ?)"
            );

            stmt.setString(1, modId);
            stmt.setString(2, version);
            stmt.setLong(3, System.currentTimeMillis());

            stmt.executeUpdate();
            stmt.close();

            // Increment mod download count
            stmt = conn.prepareStatement("UPDATE mods SET downloads = downloads + 1 WHERE id = ?");
            stmt.setString(1, modId);
            stmt.executeUpdate();
            stmt.close();

            conn.commit();
            conn.setAutoCommit(true);

        } catch (SQLException e) {
            conn.rollback();
            conn.setAutoCommit(true);
            throw e;
        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Creates a new user.
     */
    public void createUser(String id, String username, String email, String apiKey, boolean admin) throws SQLException {
        Connection conn = getConnection();

        try {
            PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO users (id, username, email, api_key, admin, created_at) VALUES (?, ?, ?, ?, ?, ?)"
            );

            stmt.setString(1, id);
            stmt.setString(2, username);
            stmt.setString(3, email);
            stmt.setString(4, apiKey);
            stmt.setInt(5, admin ? 1 : 0);
            stmt.setLong(6, System.currentTimeMillis());

            stmt.executeUpdate();
            stmt.close();

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Validates an API key.
     */
    public boolean validateApiKey(String apiKey) {
        try {
            Connection conn = getConnection();

            try {
                PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE api_key = ?");
                stmt.setString(1, apiKey);

                ResultSet rs = stmt.executeQuery();
                boolean valid = rs.next() && rs.getInt(1) > 0;

                rs.close();
                stmt.close();

                return valid;

            } finally {
                releaseConnection(conn);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Failed to validate API key", e);
            return false;
        }
    }

    /**
     * Gets user ID from API key.
     */
    public String getUserIdFromApiKey(String apiKey) throws SQLException {
        Connection conn = getConnection();

        try {
            PreparedStatement stmt = conn.prepareStatement("SELECT id FROM users WHERE api_key = ?");
            stmt.setString(1, apiKey);

            ResultSet rs = stmt.executeQuery();
            String userId = rs.next() ? rs.getString("id") : null;

            rs.close();
            stmt.close();

            return userId;

        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Converts ResultSet to mod map.
     */
    private Map<String, Object> resultSetToModMap(ResultSet rs) throws SQLException {
        Map<String, Object> mod = new HashMap<>();

        mod.put("id", rs.getString("id"));
        mod.put("name", rs.getString("name"));
        mod.put("author", rs.getString("author"));
        mod.put("version", rs.getString("version"));
        mod.put("description", rs.getString("description"));
        mod.put("category", rs.getString("category"));
        mod.put("filePath", rs.getString("file_path"));
        mod.put("downloads", rs.getInt("downloads"));
        mod.put("rating", rs.getDouble("rating"));
        mod.put("ratingCount", rs.getInt("rating_count"));
        mod.put("createdAt", rs.getLong("created_at"));
        mod.put("updatedAt", rs.getLong("updated_at"));

        return mod;
    }

    /**
     * Closes all database connections.
     */
    public void close() {
        synchronized (poolLock) {
            for (Connection conn : connectionPool) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    LOGGER.log(Level.WARNING, "Failed to close connection", e);
                }
            }
            connectionPool.clear();
        }
    }
}
