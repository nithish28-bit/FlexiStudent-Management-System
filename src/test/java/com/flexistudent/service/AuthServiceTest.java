package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.dao.UserDao;
import com.flexistudent.dto.UserDto;
import com.flexistudent.exception.AuthenticationException;
import com.flexistudent.model.Admin;
import com.flexistudent.model.Student;
import com.flexistudent.model.enums.UserRole;
import com.flexistudent.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserDao userDao;

    @Mock
    private StudentDao studentDao;

    @Mock
    private AuditLogDao auditLogDao;

    private AuthService authService;

    @BeforeEach
    public void setup() {
        authService = new AuthService(userDao, studentDao, auditLogDao);
    }

    @Test
    @DisplayName("Successful Admin login returns safe UserDto")
    public void testSuccessfulAdminLogin() {
        String rawPassword = "adminSecretPassword123";
        String hashedPassword = PasswordUtil.hashPassword(rawPassword);

        Admin admin = new Admin(1, "admin", hashedPassword, "admin@college.edu");
        when(userDao.findByUsernameOrEmail("admin")).thenReturn(admin);

        UserDto dto = authService.authenticate("admin", rawPassword, "127.0.0.1");

        assertNotNull(dto);
        assertEquals(1, dto.getUserId());
        assertEquals("admin", dto.getUsername());
        assertEquals("ADMIN", dto.getRole());
        assertEquals("/admin/dashboard", dto.getDashboardUrl());
        verify(auditLogDao).log(eq(1), eq("LOGIN_SUCCESS"), anyString(), eq(1), anyString(), anyString());
    }

    @Test
    @DisplayName("Successful Student login hydates academic profile into UserDto")
    public void testSuccessfulStudentLogin() {
        String rawPassword = "studentPassword123";
        String hashedPassword = PasswordUtil.hashPassword(rawPassword);

        Student studentUser = new Student(2, "21cs001", hashedPassword, "aarav@college.edu",
                "21CS001", "Aarav Sharma", "CSE", 4);
        studentUser.setStudentId(101);
        studentUser.setCgpa(new BigDecimal("8.92"));

        when(userDao.findByUsernameOrEmail("21cs001")).thenReturn(studentUser);
        when(studentDao.findByUserId(2)).thenReturn(studentUser);

        UserDto dto = authService.authenticate("21cs001", rawPassword, "127.0.0.1");

        assertNotNull(dto);
        assertEquals(2, dto.getUserId());
        assertEquals(101, dto.getStudentId());
        assertEquals("21CS001", dto.getRegisterNumber());
        assertEquals("Aarav Sharma", dto.getDisplayName());
        assertEquals("STUDENT", dto.getRole());
        assertEquals("/student/dashboard", dto.getDashboardUrl());
    }

    @Test
    @DisplayName("Failed login with unknown username throws AuthenticationException")
    public void testUnknownUserLogin() {
        when(userDao.findByUsernameOrEmail("ghost_user")).thenReturn(null);

        assertThrows(AuthenticationException.class, () ->
                authService.authenticate("ghost_user", "anyPassword", "127.0.0.1"));

        verify(auditLogDao).log(isNull(), eq("LOGIN_FAILED"), anyString(), isNull(), anyString(), anyString());
    }

    @Test
    @DisplayName("Failed login with incorrect password throws AuthenticationException")
    public void testIncorrectPasswordLogin() {
        String validHash = PasswordUtil.hashPassword("correctPassword");
        Admin admin = new Admin(1, "admin", validHash, "admin@college.edu");
        when(userDao.findByUsernameOrEmail("admin")).thenReturn(admin);

        assertThrows(AuthenticationException.class, () ->
                authService.authenticate("admin", "wrongPassword", "127.0.0.1"));

        verify(auditLogDao).log(eq(1), eq("LOGIN_FAILED"), anyString(), eq(1), anyString(), anyString());
    }

    @Test
    @DisplayName("Login with disabled account throws AuthenticationException")
    public void testDisabledAccountLogin() {
        String validHash = PasswordUtil.hashPassword("correctPassword");
        Admin admin = new Admin(1, "admin", validHash, "admin@college.edu");
        admin.setActive(false);
        when(userDao.findByUsernameOrEmail("admin")).thenReturn(admin);

        assertThrows(AuthenticationException.class, () ->
                authService.authenticate("admin", "correctPassword", "127.0.0.1"));
    }

    @Test
    @DisplayName("Empty credentials throw AuthenticationException immediately")
    public void testEmptyCredentials() {
        assertThrows(AuthenticationException.class, () -> authService.authenticate("", "pass", "127.0.0.1"));
        assertThrows(AuthenticationException.class, () -> authService.authenticate("user", "", "127.0.0.1"));
        assertThrows(AuthenticationException.class, () -> authService.authenticate(null, "pass", "127.0.0.1"));
    }
}
