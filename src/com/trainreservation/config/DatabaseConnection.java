package com.trainreservation.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Provides JDBC connections to the MySQL train_reservation database.
 */
public final class DatabaseConnection {

    private static DatabaseConfig cachedConfig;

    private DatabaseConnection() {
    }

    private static synchronized DatabaseConfig getConfig() {
        if (cachedConfig == null) {
            cachedConfig = DatabaseConfig.load();
        }
        return cachedConfig;
    }

    /**
     * Clears the cached configuration so db.properties is re-read on next connection.
     */
    public static synchronized void reloadConfig() {
        cachedConfig = null;
    }

    /**
     * Opens a new JDBC Connection using settings from config/db.properties.
     */
    public static Connection getConnection() throws SQLException {
        DatabaseConfig config = getConfig();
        return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
    }

    /**
     * Checks whether a database connection can be established cleanly.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(3);
        } catch (SQLException | IllegalStateException e) {
            return false;
        }
    }
}
