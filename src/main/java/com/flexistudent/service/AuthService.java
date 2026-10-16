package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.dao.UserDao;
import com.flexistudent.dto.UserDto;
import com.flexistudent.exception.AuthenticationException;
import com.flexistudent.model.Student;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.UserRole;
import com.flexistudent.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Service managing user authentication, login validation, and safe session identity DTOs.
 */
public class AuthService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);

    private final UserDao userDao;
    private final StudentDao studentDao;
    private final AuditLogDao auditLogDao;

    public AuthService() {
        this(new UserDao(), new StudentDao(), new AuditLogDao());
    }

    public AuthService(UserDao userDao, StudentDao studentDao, AuditLogDao auditLogDao) {
        this.userDao = userDao;
        this.studentDao = studentDao;
        this.auditLogDao = auditLogDao;
    }

    /**
     * Authenticates credentials and returns a safe UserDto without password hashes.
     *
     * @param usernameOrEmail user provided username or email
     * @param password plaintext password
     * @param ipAddress client IP for audit logging
     * @return safe UserDto
     * @throws AuthenticationException if authentication fails
     */
    public UserDto authenticate(String usernameOrEmail, String password, String ipAddress) {
        if (usernameOrEmail == null || usernameOrEmail.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Username and password are required.");
        }

        String identifier = usernameOrEmail.trim();
        User user = userDao.findByUsernameOrEmail(identifier);

        if (user == null) {
            auditLogDao.log(null, "LOGIN_FAILED", "app_users", null, "Failed login attempt for identifier: " + identifier, ipAddress);
            throw new AuthenticationException("Invalid username/email or password.");
        }

        if (!user.isActive()) {
            auditLogDao.log(user.getUserId(), "LOGIN_BLOCKED", "app_users", user.getUserId(), "Login attempt on disabled account", ipAddress);
            throw new AuthenticationException("Account is disabled. Please contact administrator.");
        }

        boolean passwordValid = PasswordUtil.verifyPassword(password, user.getPasswordHash());
        if (!passwordValid) {
            auditLogDao.log(user.getUserId(), "LOGIN_FAILED", "app_users", user.getUserId(), "Invalid password for user: " + user.getUsername(), ipAddress);
            throw new AuthenticationException("Invalid username/email or password.");
        }

        // Audit successful login
        auditLogDao.log(user.getUserId(), "LOGIN_SUCCESS", "app_users", user.getUserId(), "Successful login", ipAddress);
        LOGGER.info("User {} successfully authenticated with role {}", user.getUsername(), user.getRole());

        // Hydrate rich student profile if role is student
        if (user.getRole() == UserRole.STUDENT) {
            Student studentProfile = studentDao.findByUserId(user.getUserId());
            if (studentProfile != null) {
                return UserDto.fromUser(studentProfile);
            }
        }

        return UserDto.fromUser(user);
    }

    /**
     * Obtains safe UserDto for an authenticated session user_id.
     */
    public UserDto getCurrentUserDto(int userId) {
        User user = userDao.findById(userId);
        if (user == null) {
            return null;
        }
        if (user.getRole() == UserRole.STUDENT) {
            Student student = studentDao.findByUserId(userId);
            if (student != null) {
                return UserDto.fromUser(student);
            }
        }
        return UserDto.fromUser(user);
    }

    /**
     * Obtains full User entity for internal service authorization checks.
     */
    public User getUserEntity(int userId) {
        User user = userDao.findById(userId);
        if (user != null && user.isStudent()) {
            Student student = studentDao.findByUserId(userId);
            if (student != null) {
                return student;
            }
        }
        return user;
    }
}
