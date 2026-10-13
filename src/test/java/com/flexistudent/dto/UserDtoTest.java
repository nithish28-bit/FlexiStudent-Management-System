package com.flexistudent.dto;

import com.flexistudent.model.Admin;
import com.flexistudent.model.Student;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class UserDtoTest {

    @Test
    @DisplayName("UserDto from Admin hides secrets and includes admin details")
    public void testAdminToDto() {
        Admin admin = new Admin(1, "sysadmin", "super_secret_hash_not_to_leak", "admin@college.edu");

        UserDto dto = UserDto.fromUser(admin);
        assertNotNull(dto);
        assertEquals(1, dto.getUserId());
        assertEquals("sysadmin", dto.getUsername());
        assertEquals("admin@college.edu", dto.getEmail());
        assertEquals("ADMIN", dto.getRole());
        assertEquals("/admin/dashboard", dto.getDashboardUrl());
        assertNull(dto.getStudentId());
    }

    @Test
    @DisplayName("UserDto from Student includes academic profile and omits secrets")
    public void testStudentToDto() {
        Student student = new Student(2, "21cs001", "student_secret_hash", "aarav@college.edu",
                "21CS001", "Aarav Sharma", "CSE", 4);
        student.setStudentId(101);
        student.setSection("A");
        student.setCgpa(new BigDecimal("8.92"));
        student.setMentorName("Dr. Ramanathan");
        student.setAvatarColor("#3B82F6");

        UserDto dto = UserDto.fromUser(student);
        assertNotNull(dto);
        assertEquals(2, dto.getUserId());
        assertEquals(101, dto.getStudentId());
        assertEquals("21CS001", dto.getRegisterNumber());
        assertEquals("Aarav Sharma", dto.getDisplayName());
        assertEquals("CSE", dto.getDepartment());
        assertEquals(4, dto.getYearOfStudy());
        assertEquals("A", dto.getSection());
        assertEquals(new BigDecimal("8.92"), dto.getCgpa());
        assertEquals("Dr. Ramanathan", dto.getMentorName());
        assertEquals("#3B82F6", dto.getAvatarColor());
        assertEquals("/student/dashboard", dto.getDashboardUrl());
    }
}
