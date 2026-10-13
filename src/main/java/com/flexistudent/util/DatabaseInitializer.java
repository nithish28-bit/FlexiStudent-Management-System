package com.flexistudent.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility to initialize schema, seed demo data, and verify database tables.
 */
public final class DatabaseInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseInitializer.class);

    private DatabaseInitializer() {
    }

    /**
     * Creates database if not exists, runs schema.sql, runs seed_demo.sql, and verifies.
     */
    public static void main(String[] args) {
        LOGGER.info("Starting FlexiStudent Database Initialization & Verification...");
        try {
            ensureDatabaseExists();
            executeSqlFile(new File("database/schema.sql"));
            executeSqlFile(new File("database/seed_demo.sql"));
            verifyDatabase();
            LOGGER.info("FlexiStudent Database successfully initialized and verified!");
        } catch (Exception e) {
            LOGGER.error("Database initialization failed: {}", e.getMessage(), e);
            System.exit(1);
        }
    }

    /**
     * Connects to MySQL server root to ensure dynamic_student_db exists.
     */
    public static void ensureDatabaseExists() throws SQLException {
        DBConnection.initializeConfiguration();
        String fullUrl = DBConnection.getJdbcUrl();
        String username = DBConnection.getDbUsername();

        // Extract base server URL without database name
        String serverUrl = fullUrl;
        int dbNameIdx = serverUrl.indexOf("/dynamic_student_db");
        if (dbNameIdx != -1) {
            String queryParams = "";
            int qIdx = serverUrl.indexOf("?");
            if (qIdx != -1) {
                queryParams = serverUrl.substring(qIdx);
            }
            serverUrl = serverUrl.substring(0, dbNameIdx + 1) + queryParams;
        }

        try (Connection conn = DriverManager.getConnection(serverUrl, username, getPasswordFromConfig())) {
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS dynamic_student_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;");
                LOGGER.info("Database dynamic_student_db ensured.");
            }
        }
    }

    /**
     * Executes SQL statements from a file.
     */
    public static void executeSqlFile(File sqlFile) throws IOException, SQLException {
        if (!sqlFile.exists()) {
            throw new IllegalArgumentException("SQL file not found: " + sqlFile.getAbsolutePath());
        }

        List<String> statements = parseSqlStatements(sqlFile);
        LOGGER.info("Executing {} ({} statements)...", sqlFile.getName(), statements.size());

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                if (!sql.trim().isEmpty()) {
                    stmt.execute(sql);
                }
            }
        }
        LOGGER.info("Successfully executed {}.", sqlFile.getName());
    }

    /**
     * Parses SQL file into individual statements separated by semicolon.
     */
    public static List<String> parseSqlStatements(File sqlFile) throws IOException {
        List<String> statements = new ArrayList<>();
        StringBuilder currentStmt = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(new FileReader(sqlFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("--") || trimmed.startsWith("/*") || trimmed.isEmpty()) {
                    continue;
                }
                currentStmt.append(line).append("\n");
                if (trimmed.endsWith(";")) {
                    statements.add(currentStmt.toString().trim());
                    currentStmt.setLength(0);
                }
            }
        }

        if (currentStmt.length() > 0 && !currentStmt.toString().trim().isEmpty()) {
            statements.add(currentStmt.toString().trim());
        }
        return statements;
    }

    /**
     * Queries and logs record counts for all 7 application tables.
     */
    public static void verifyDatabase() throws SQLException {
        String[] tables = {
            "app_users",
            "students",
            "information_requests",
            "dynamic_fields",
            "student_submissions",
            "student_submission_answers",
            "audit_logs"
        };

        LOGGER.info("Verifying database tables and record counts:");
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String table : tables) {
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table)) {
                    if (rs.next()) {
                        int count = rs.getInt(1);
                        LOGGER.info(" - Table '{}': {} rows", table, count);
                        System.out.printf("TABLE_VERIFY: %-30s | %d rows%n", table, count);
                    }
                }
            }
        }
    }

    private static String getPasswordFromConfig() {
        try {
            java.lang.reflect.Field field = DBConnection.class.getDeclaredField("dbPassword");
            field.setAccessible(true);
            return (String) field.get(null);
        } catch (Exception e) {
            return "";
        }
    }
}
