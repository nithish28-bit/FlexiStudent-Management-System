package com.flexistudent.dao;

import com.flexistudent.util.DBConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

public class DatabaseLiveIntegrationTest {

    @Test
    @DisplayName("Verify live MySQL connection validity")
    public void testLiveConnection() {
        assertTrue(DBConnection.isConnectionValid(5), "Database should be reachable and respond within 5 seconds");
    }

    @Test
    @DisplayName("Verify all 7 normalized tables exist and contain seeded records")
    public void testTableCounts() throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            assertNotNull(conn, "Connection must not be null");
            assertTableCount(conn, "app_users", 9);
            assertTableCount(conn, "students", 8);
            assertTableCount(conn, "information_requests", 5);
            assertTableCount(conn, "dynamic_fields", 21);
            assertTableCount(conn, "student_submissions", 10);
            assertTableCount(conn, "student_submission_answers", 26);
            assertTableCount(conn, "audit_logs", 4);
        }
    }

    @Test
    @DisplayName("Verify relational integrity across requests, fields, submissions, and answers")
    public void testRelationalIntegrity() throws SQLException {
        String query = """
            SELECT r.title, f.field_label, s.receipt_id, a.response_value
            FROM student_submissions s
            JOIN information_requests r ON s.request_id = r.request_id
            JOIN student_submission_answers a ON s.submission_id = a.submission_id
            JOIN dynamic_fields f ON a.field_id = f.field_id
            WHERE s.receipt_id = 'RCP-20261002-A1B2'
            ORDER BY f.display_order;
            """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {

            int answerCount = 0;
            while (rs.next()) {
                answerCount++;
                assertEquals("Hostel Room Allocation Form", rs.getString("title"));
                assertNotNull(rs.getString("field_label"));
                assertNotNull(rs.getString("response_value"));
            }
            assertEquals(4, answerCount, "Hostel allocation submission RCP-20261002-A1B2 must contain 4 field answers");
        }
    }

    private void assertTableCount(Connection conn, String table, int expectedMinimum) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = stmt.executeQuery()) {
            assertTrue(rs.next(), "Count query should return a row for table: " + table);
            int count = rs.getInt(1);
            assertTrue(count >= expectedMinimum,
                String.format("Table '%s' expected at least %d rows, found %d", table, expectedMinimum, count));
        }
    }
}
