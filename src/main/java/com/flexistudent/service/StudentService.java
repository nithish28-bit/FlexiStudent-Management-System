package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.ResourceNotFoundException;
import com.flexistudent.exception.ValidationException;
import com.flexistudent.model.Student;
import com.flexistudent.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Service managing student directory, profile lookups, and role-based access restrictions.
 */
public class StudentService {

    private static final Logger LOGGER = LoggerFactory.getLogger(StudentService.class);

    private final StudentDao studentDao;
    private final AuditLogDao auditLogDao;

    public StudentService() {
        this(new StudentDao(), new AuditLogDao());
    }

    public StudentService(StudentDao studentDao, AuditLogDao auditLogDao) {
        this.studentDao = studentDao;
        this.auditLogDao = auditLogDao;
    }

    /**
     * Retrieves student profile by studentId enforcing ownership or admin privileges.
     */
    public Student getStudentProfile(int studentId, User currentUser) {
        requireAuthenticated(currentUser);

        Student student = studentDao.findById(studentId);
        if (student == null) {
            throw new ResourceNotFoundException("Student profile not found for ID: " + studentId);
        }

        enforceStudentOwnershipOrAdmin(student, currentUser, "view this student profile");
        return student;
    }

    /**
     * Retrieves student profile by userId enforcing ownership or admin privileges.
     */
    public Student getStudentByUserId(int userId, User currentUser) {
        requireAuthenticated(currentUser);

        Student student = studentDao.findByUserId(userId);
        if (student == null) {
            throw new ResourceNotFoundException("Student profile not found for user ID: " + userId);
        }

        enforceStudentOwnershipOrAdmin(student, currentUser, "view this student profile");
        return student;
    }

    /**
     * Retrieves all students. Administrator privilege required.
     */
    public List<Student> getAllStudents(User currentUser) {
        requireAdmin(currentUser, "view the full student directory");
        return studentDao.findAll();
    }

    /**
     * Retrieves students filtered by department. Administrator privilege required.
     */
    public List<Student> getStudentsByDepartment(String department, User currentUser) {
        requireAdmin(currentUser, "filter students by department");
        if (department == null || department.trim().isEmpty() || department.equalsIgnoreCase("All")) {
            return studentDao.findAll();
        }
        return studentDao.findByDepartment(department.trim());
    }

    /**
     * Updates student profile details with validation.
     */
    public boolean updateStudentProfile(Student student, User currentUser) {
        requireAuthenticated(currentUser);
        if (student == null || student.getStudentId() == null) {
            throw new ValidationException("Student profile must have a valid studentId");
        }

        Student existing = studentDao.findById(student.getStudentId());
        if (existing == null) {
            throw new ResourceNotFoundException("Student not found for ID: " + student.getStudentId());
        }

        enforceStudentOwnershipOrAdmin(existing, currentUser, "update this student profile");

        // Preserve immutable fields if updated by non-admin student
        if (!currentUser.isAdmin()) {
            student.setRegisterNumber(existing.getRegisterNumber());
            student.setDepartment(existing.getDepartment());
            student.setYearOfStudy(existing.getYearOfStudy());
            student.setCgpa(existing.getCgpa());
        }

        boolean updated = studentDao.update(student);
        if (updated) {
            auditLogDao.log(currentUser.getUserId(), "UPDATE_STUDENT", "students", student.getStudentId(),
                    "Profile updated for student: " + student.getRegisterNumber(), null);
        }
        return updated;
    }

    private void requireAuthenticated(User user) {
        if (user == null) {
            throw new AuthorizationException("Authentication required to access student resources.");
        }
    }

    private void requireAdmin(User user, String actionDescription) {
        requireAuthenticated(user);
        if (!user.isAdmin()) {
            throw new AuthorizationException("Access denied: Only administrators can " + actionDescription + ".");
        }
    }

    private void enforceStudentOwnershipOrAdmin(Student target, User currentUser, String actionDescription) {
        if (currentUser.isAdmin()) {
            return;
        }
        if (!currentUser.getUserId().equals(target.getUserId())) {
            throw new AuthorizationException("Access denied: You are only permitted to " + actionDescription + " for your own account.");
        }
    }
}
