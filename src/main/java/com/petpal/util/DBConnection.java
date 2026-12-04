package com.petpal.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Opens a new MySQL connection using settings from config.properties. */
public final class DBConnection {
    private static final Path EXTERNAL_CONFIG = Path.of("config.properties");

    private DBConnection() {
    }

    /** Opens one database connection; callers must close it with try-with-resources. */
    public static Connection getConnection() throws SQLException {
        Properties config;
        try {
            config = loadConfig();
        } catch (IOException exception) {
            throw new SQLException("Could not read config.properties.", exception);
        }

        String url = requiredProperty(config, "db.url");
        String username = requiredProperty(config, "db.username");
        String password = config.getProperty("db.password");
        if (password == null) {
            throw new SQLException("Missing db.password in config.properties.");
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("MySQL Connector/J is missing from the application classpath.", exception);
        }

        Properties credentials = new Properties();
        credentials.setProperty("user", username);
        credentials.setProperty("password", password);
        return DriverManager.getConnection(url, credentials);
    }

    private static Properties loadConfig() throws IOException {
        Properties properties = new Properties();
        if (Files.isRegularFile(EXTERNAL_CONFIG)) {
            try (InputStream input = Files.newInputStream(EXTERNAL_CONFIG)) {
                properties.load(input);
                return properties;
            }
        }

        try (InputStream input = DBConnection.class.getResourceAsStream("/config.properties")) {
            if (input == null) {
                throw new IOException("config.properties was not found in the working directory or application resources.");
            }
            properties.load(input);
        }
        return properties;
    }

    private static String requiredProperty(Properties properties, String key) throws SQLException {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new SQLException("Missing or empty " + key + " in config.properties.");
        }
        return value.trim();
    }
}
