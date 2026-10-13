package com.flexistudent.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Thread-safe Database Connection utility.
 * Loads configuration with precedence:
 * 1. Environment variables (DB_URL, DB_USER, DB_PASSWORD)
 * 2. External config file (config/db.properties)
 * 3. Classpath resource (db.properties)
 * 4. Local fallback defaults
 */
public final class DBConnection {

    private static final Logger LOGGER = LoggerFactory.getLogger(DBConnection.class);

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/dynamic_student_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";

    private static String jdbcUrl;
    private static String dbUsername;
    private static String dbPassword;
    private static String driverClassName;

    static {
        initializeConfiguration();
    }

    private DBConnection() {
        // Prevent direct instantiation
    }

    /**
     * Initializes configuration from properties or environment.
     */
    public static synchronized void initializeConfiguration() {
        Properties props = new Properties();

        // 1. Try config/db.properties relative to working directory
        File externalConfigFile = new File("config/db.properties");
        if (externalConfigFile.exists()) {
            try (InputStream in = new FileInputStream(externalConfigFile)) {
                props.load(in);
                LOGGER.info("Loaded database configuration from {}", externalConfigFile.getAbsolutePath());
            } catch (Exception e) {
                LOGGER.warn("Failed to load {}: {}", externalConfigFile.getName(), e.getMessage());
            }
        }

        // 2. Try classpath if not yet found
        if (props.isEmpty()) {
            try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (in != null) {
                    props.load(in);
                    LOGGER.info("Loaded database configuration from classpath db.properties");
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to read classpath db.properties: {}", e.getMessage());
            }
        }

        // Resolve driver
        driverClassName = System.getenv("DB_DRIVER");
        if (driverClassName == null) {
            driverClassName = props.getProperty("db.driver", DEFAULT_DRIVER);
        }

        // Resolve URL
        jdbcUrl = System.getenv("DB_URL");
        if (jdbcUrl == null) {
            jdbcUrl = props.getProperty("db.url", DEFAULT_URL);
        }

        // Resolve Username
        dbUsername = System.getenv("DB_USERNAME");
        if (dbUsername == null) {
            dbUsername = System.getenv("DB_USER");
        }
        if (dbUsername == null) {
            dbUsername = props.getProperty("db.username", props.getProperty("db.user", DEFAULT_USER));
        }

        // Resolve Password
        dbPassword = System.getenv("DB_PASSWORD");
        if (dbPassword == null) {
            dbPassword = props.getProperty("db.password", DEFAULT_PASSWORD);
        }

        // Register JDBC driver
        try {
            Class.forName(driverClassName);
            LOGGER.info("Registered JDBC Driver: {}", driverClassName);
        } catch (ClassNotFoundException e) {
            LOGGER.error("MySQL JDBC Driver class not found: {}", driverClassName, e);
        }
    }

    /**
     * Obtains a fresh database connection.
     * Callers must close the returned connection, preferably using try-with-resources.
     *
     * @return active java.sql.Connection
     * @throws SQLException if a connection cannot be established
     */
    public static Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(jdbcUrl, dbUsername, dbPassword);
        } catch (SQLException ex) {
            LOGGER.error("Failed to acquire JDBC Connection to {}: {}", jdbcUrl, ex.getMessage());
            throw ex;
        }
    }

    /**
     * Checks whether the database is reachable.
     *
     * @param timeoutSeconds timeout in seconds
     * @return true if valid connection can be opened and validated, false otherwise
     */
    public static boolean isConnectionValid(int timeoutSeconds) {
        try (Connection conn = getConnection()) {
            return conn.isValid(timeoutSeconds);
        } catch (Exception e) {
            LOGGER.debug("Connection validation check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Override credentials programmatically (useful for testing or profile switches).
     */
    public static synchronized void setCredentials(String url, String user, String password) {
        jdbcUrl = url;
        dbUsername = user;
        dbPassword = password;
        LOGGER.info("Database credentials updated programmatically for URL: {}", url);
    }

    public static String getJdbcUrl() {
        return jdbcUrl;
    }

    public static String getDbUsername() {
        return dbUsername;
    }
}
