package com.flexistudent.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class DBConnectionTest {

    @Test
    public void testConfigurationDefaults() {
        assertNotNull(DBConnection.getJdbcUrl());
        assertTrue(DBConnection.getJdbcUrl().contains("dynamic_student_db"));
        assertNotNull(DBConnection.getDbUsername());
        assertEquals("root", DBConnection.getDbUsername());
    }

    @Test
    public void testSetCredentialsProgrammatically() {
        String testUrl = "jdbc:mysql://localhost:3306/test_db";
        String testUser = "test_user";
        String testPass = "test_pass";

        DBConnection.setCredentials(testUrl, testUser, testPass);
        assertEquals(testUrl, DBConnection.getJdbcUrl());
        assertEquals(testUser, DBConnection.getDbUsername());

        // Re-initialize to restore configured values
        DBConnection.initializeConfiguration();
    }
}
