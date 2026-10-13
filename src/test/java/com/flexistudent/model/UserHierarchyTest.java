package com.flexistudent.model;

import com.flexistudent.model.enums.UserRole;
import com.flexistudent.util.JsonUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class UserHierarchyTest {

    @Test
    @DisplayName("Admin inheritance and polymorphic dispatch")
    public void testAdminPolymorphism() {
        User admin = new Admin(1, "admin_user", "hash123", "admin@college.edu");

        assertEquals(UserRole.ADMIN, admin.getRole());
        assertTrue(admin.isAdmin());
        assertFalse(admin.isStudent());
        assertEquals("/admin/dashboard", admin.getDashboardUrl());
        assertEquals("admin_user", admin.getDisplayName());
        assertTrue(admin.hasRole(UserRole.ADMIN));
    }

    @Test
    @DisplayName("Student inheritance and polymorphic dispatch")
    public void testStudentPolymorphism() {
        Student student = new Student(2, "21cs001", "hash456", "aarav@college.edu",
                "21CS001", "Aarav Sharma", "CSE", 4);
        student.setCgpa(new BigDecimal("8.92"));

        User userRef = student; // Polymorphic reference
        assertEquals(UserRole.STUDENT, userRef.getRole());
        assertTrue(userRef.isStudent());
        assertFalse(userRef.isAdmin());
        assertEquals("/student/dashboard", userRef.getDashboardUrl());
        assertEquals("Aarav Sharma", userRef.getDisplayName());

        assertEquals("21CS001", student.getRegisterNumber());
        assertEquals(new BigDecimal("8.92"), student.getCgpa());
    }

    @Test
    @DisplayName("Student validation logic for CGPA and YearOfStudy")
    public void testStudentValidation() {
        Student student = new Student();

        // Valid CGPA
        student.setCgpa(new BigDecimal("9.50"));
        assertEquals(new BigDecimal("9.50"), student.getCgpa());

        // Invalid CGPA (< 0)
        assertThrows(IllegalArgumentException.class, () -> student.setCgpa(new BigDecimal("-1.0")));

        // Invalid CGPA (> 10)
        assertThrows(IllegalArgumentException.class, () -> student.setCgpa(new BigDecimal("10.01")));

        // Valid Year of Study
        student.setYearOfStudy(3);
        assertEquals(3, student.getYearOfStudy());

        // Invalid Year of Study
        assertThrows(IllegalArgumentException.class, () -> student.setYearOfStudy(0));
        assertThrows(IllegalArgumentException.class, () -> student.setYearOfStudy(7));
    }

    @Test
    @DisplayName("User validation for email and username")
    public void testUserValidation() {
        Admin admin = new Admin();

        assertThrows(IllegalArgumentException.class, () -> admin.setUsername("   "));
        assertThrows(IllegalArgumentException.class, () -> admin.setEmail("invalid-email"));

        admin.setUsername("valid_user");
        admin.setEmail("valid@test.com");
        assertEquals("valid_user", admin.getUsername());
        assertEquals("valid@test.com", admin.getEmail());
    }

    @Test
    @DisplayName("Password hash is ignored in JSON serialization")
    public void testJsonSecurityPasswordIgnored() throws Exception {
        Admin admin = new Admin(1, "admin", "secret_hash_value", "admin@college.edu");

        String json = JsonUtil.toJson(admin);
        assertFalse(json.contains("secret_hash_value"), "Password hash must NOT be in JSON output");
        assertFalse(json.contains("passwordHash"), "passwordHash property must be omitted from JSON");
    }
}
