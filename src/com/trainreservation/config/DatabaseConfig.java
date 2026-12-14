package com.trainreservation.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads database connection settings from config/db.properties.
 */
public final class DatabaseConfig {

    private static final Path CONFIG_PATH = Path.of("config", "db.properties");

    private final String url;
    private final String user;
    private final String password;

    private DatabaseConfig(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Reads and validates config/db.properties from the working directory.
     */
    public static DatabaseConfig load() {
        if (!Files.exists(CONFIG_PATH)) {
            throw new IllegalStateException(
                    "Database config file not found at: " + CONFIG_PATH.toAbsolutePath());
        }

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read database config file.", e);
        }

        String url = trimToEmpty(props.getProperty("db.url"));
        String user = trimToEmpty(props.getProperty("db.user"));
        String password = props.getProperty("db.password");

        if (url.isEmpty()) {
            throw new IllegalStateException("Missing 'db.url' in config/db.properties.");
        }
        if (user.isEmpty()) {
            throw new IllegalStateException("Missing 'db.user' in config/db.properties.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Missing 'db.password' in config/db.properties. Please fill in your MySQL password.");
        }

        return new DatabaseConfig(url, user, password);
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public String toString() {
        return "DatabaseConfig{url='" + url + "', user='" + user + "', password='***'}";
    }
}
