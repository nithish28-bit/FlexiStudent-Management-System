package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.ResourceNotFoundException;
import com.flexistudent.model.Admin;
import com.flexistudent.model.Student;
import com.flexistudent.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class StudentServiceTest {

    @Mock
    private StudentDao studentDao;

    @Mock
    private AuditLogDao auditLogDao;

    private StudentService studentService;

    private Admin adminUser;
    private Student student1User;
    private Student student2User;

    @BeforeEach
    public void setup() {
        studentService = new StudentService(studentDao, auditLogDao);

        adminUser = new Admin(1, "admin", "hash", "admin@college.edu");

        student1User = new Student(2, "21cs001", "hash", "aarav@college.edu", "21CS001", "Aarav", "CSE", 4);
        student1User.setStudentId(10);

        student2User = new Student(3, "21cs015", "hash", "ananya@college.edu", "21CS015", "Ananya", "CSE", 4);
        student2User.setStudentId(20);
    }

    @Test
    @DisplayName("Admin can view any student profile")
    public void testAdminCanViewAnyProfile() {
        when(studentDao.findById(10)).thenReturn(student1User);

        Student result = studentService.getStudentProfile(10, adminUser);
        assertNotNull(result);
        assertEquals("21CS001", result.getRegisterNumber());
    }

    @Test
    @DisplayName("Student can view their own profile")
    public void testStudentCanViewOwnProfile() {
        when(studentDao.findById(10)).thenReturn(student1User);

        Student result = studentService.getStudentProfile(10, student1User);
        assertNotNull(result);
        assertEquals("21CS001", result.getRegisterNumber());
    }

    @Test
    @DisplayName("Student CANNOT view another student's profile (throws AuthorizationException)")
    public void testStudentCannotViewOtherProfile() {
        when(studentDao.findById(20)).thenReturn(student2User);

        // Student 1 tries to view Student 2's profile
        assertThrows(AuthorizationException.class, () ->
                studentService.getStudentProfile(20, student1User));
    }

    @Test
    @DisplayName("Student CANNOT list all students (throws AuthorizationException)")
    public void testStudentCannotListAllStudents() {
        assertThrows(AuthorizationException.class, () ->
                studentService.getAllStudents(student1User));
    }

    @Test
    @DisplayName("Admin can list all students")
    public void testAdminCanListAllStudents() {
        when(studentDao.findAll()).thenReturn(List.of(student1User, student2User));

        List<Student> list = studentService.getAllStudents(adminUser);
        assertEquals(2, list.size());
    }

    @Test
    @DisplayName("Non-existent student profile throws ResourceNotFoundException")
    public void testNotFoundStudentProfile() {
        when(studentDao.findById(999)).thenReturn(null);

        assertThrows(ResourceNotFoundException.class, () ->
                studentService.getStudentProfile(999, adminUser));
    }
}
