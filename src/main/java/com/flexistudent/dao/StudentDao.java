package com.flexistudent.dao;

import com.flexistudent.model.Student;
import com.flexistudent.model.enums.UserRole;
import com.flexistudent.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Student profiles and academic records.
 */
public class StudentDao {

    private static final Logger LOGGER = LoggerFactory.getLogger(StudentDao.class);

    private static final String SELECT_BASE = """
        SELECT s.student_id, s.user_id, s.register_number, s.full_name, s.department,
               s.year_of_study, s.section, s.phone_number, s.cgpa, s.mentor_name, s.avatar_color,
               s.created_at AS student_created_at, s.updated_at AS student_updated_at,
               u.username, u.email, u.password_hash, u.is_active, u.created_at AS user_created_at
        FROM students s
        JOIN app_users u ON s.user_id = u.user_id
        """;

    /**
     * Finds student profile by student_id primary key.
     */
    public Student findById(int studentId) {
        String sql = SELECT_BASE + " WHERE s.student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToStudent(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding student by ID {}: {}", studentId, e.getMessage());
        }
        return null;
    }

    /**
     * Finds student profile by user_id foreign key.
     */
    public Student findByUserId(int userId) {
        String sql = SELECT_BASE + " WHERE s.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToStudent(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding student by user ID {}: {}", userId, e.getMessage());
        }
        return null;
    }

    /**
     * Finds student profile by register_number.
     */
    public Student findByRegisterNumber(String registerNumber) {
        if (registerNumber == null || registerNumber.trim().isEmpty()) {
            return null;
        }
        String sql = SELECT_BASE + " WHERE LOWER(s.register_number) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, registerNumber.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToStudent(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding student by register number {}: {}", registerNumber, e.getMessage());
        }
        return null;
    }

    /**
     * Retrieves all student records.
     */
    public List<Student> findAll() {
        List<Student> list = new ArrayList<>();
        String sql = SELECT_BASE + " ORDER BY s.register_number ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRowToStudent(rs));
            }
        } catch (SQLException e) {
            LOGGER.error("Error listing all students: {}", e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves students filtered by department.
     */
    public List<Student> findByDepartment(String department) {
        List<Student> list = new ArrayList<>();
        String sql = SELECT_BASE + " WHERE LOWER(s.department) = LOWER(?) ORDER BY s.register_number ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, department.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToStudent(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding students by department {}: {}", department, e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves students filtered by department and academic year.
     */
    public List<Student> findByDepartmentAndYear(String department, int yearOfStudy) {
        List<Student> list = new ArrayList<>();
        String sql = SELECT_BASE + " WHERE LOWER(s.department) = LOWER(?) AND s.year_of_study = ? ORDER BY s.register_number ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, department.trim());
            stmt.setInt(2, yearOfStudy);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToStudent(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding students by dept {} and year {}: {}", department, yearOfStudy, e.getMessage());
        }
        return list;
    }

    /**
     * Creates a new Student record. If user_id is null, creates both user and student in a transaction.
     */
    public boolean create(Student student) {
        if (student == null || student.getRegisterNumber() == null) {
            return false;
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Create or ensure app_user exists
            if (student.getUserId() == null) {
                String userSql = "INSERT INTO app_users (username, password_hash, role, email, is_active) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement userStmt = conn.prepareStatement(userSql, Statement.RETURN_GENERATED_KEYS)) {
                    userStmt.setString(1, student.getUsername());
                    userStmt.setString(2, student.getPasswordHash());
                    userStmt.setString(3, UserRole.STUDENT.getValue());
                    userStmt.setString(4, student.getEmail());
                    userStmt.setBoolean(5, student.isActive());

                    int userAffected = userStmt.executeUpdate();
                    if (userAffected == 0) {
                        conn.rollback();
                        return false;
                    }
                    try (ResultSet keys = userStmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            student.setUserId(keys.getInt(1));
                        }
                    }
                }
            }

            // 2. Insert students profile
            String studentSql = """
                INSERT INTO students (user_id, register_number, full_name, department, year_of_study, section, phone_number, cgpa, mentor_name, avatar_color)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            try (PreparedStatement stmt = conn.prepareStatement(studentSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, student.getUserId());
                stmt.setString(2, student.getRegisterNumber());
                stmt.setString(3, student.getFullName());
                stmt.setString(4, student.getDepartment());
                stmt.setInt(5, student.getYearOfStudy());
                stmt.setString(6, student.getSection());
                stmt.setString(7, student.getPhoneNumber());
                stmt.setBigDecimal(8, student.getCgpa() != null ? student.getCgpa() : BigDecimal.ZERO);
                stmt.setString(9, student.getMentorName());
                stmt.setString(10, student.getAvatarColor() != null ? student.getAvatarColor() : "#3B82F6");

                int affected = stmt.executeUpdate();
                if (affected > 0) {
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            student.setStudentId(keys.getInt(1));
                        }
                    }
                    conn.commit();
                    return true;
                } else {
                    conn.rollback();
                    return false;
                }
            }
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rbEx) {
                    LOGGER.error("Rollback failed: {}", rbEx.getMessage());
                }
            }
            LOGGER.error("Error creating student {}: {}", student.getRegisterNumber(), e.getMessage());
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException closeEx) {
                    LOGGER.error("Error closing connection: {}", closeEx.getMessage());
                }
            }
        }
    }

    /**
     * Updates an existing student profile.
     */
    public boolean update(Student student) {
        if (student == null || student.getStudentId() == null) {
            return false;
        }
        String sql = """
            UPDATE students
            SET full_name = ?, department = ?, year_of_study = ?, section = ?,
                phone_number = ?, cgpa = ?, mentor_name = ?, avatar_color = ?
            WHERE student_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, student.getFullName());
            stmt.setString(2, student.getDepartment());
            stmt.setInt(3, student.getYearOfStudy());
            stmt.setString(4, student.getSection());
            stmt.setString(5, student.getPhoneNumber());
            stmt.setBigDecimal(6, student.getCgpa() != null ? student.getCgpa() : BigDecimal.ZERO);
            stmt.setString(7, student.getMentorName());
            stmt.setString(8, student.getAvatarColor() != null ? student.getAvatarColor() : "#3B82F6");
            stmt.setInt(9, student.getStudentId());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error updating student ID {}: {}", student.getStudentId(), e.getMessage());
        }
        return false;
    }

    /**
     * Deletes student by student_id. Also removes underlying app_user.
     */
    public boolean delete(int studentId) {
        Student s = findById(studentId);
        if (s == null) {
            return false;
        }
        // Deleting the app_user automatically cascades to students table via ON DELETE CASCADE
        String sql = "DELETE FROM app_users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, s.getUserId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error deleting student ID {}: {}", studentId, e.getMessage());
        }
        return false;
    }

    private Student mapRowToStudent(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setStudentId(rs.getInt("student_id"));
        s.setUserId(rs.getInt("user_id"));
        s.setRegisterNumber(rs.getString("register_number"));
        s.setFullName(rs.getString("full_name"));
        s.setDepartment(rs.getString("department"));
        s.setYearOfStudy(rs.getInt("year_of_study"));
        s.setSection(rs.getString("section"));
        s.setPhoneNumber(rs.getString("phone_number"));
        s.setCgpa(rs.getBigDecimal("cgpa"));
        s.setMentorName(rs.getString("mentor_name"));
        s.setAvatarColor(rs.getString("avatar_color"));

        // User account details
        s.setUsername(rs.getString("username"));
        s.setEmail(rs.getString("email"));
        s.setPasswordHash(rs.getString("password_hash"));
        s.setActive(rs.getBoolean("is_active"));

        Timestamp createdTs = rs.getTimestamp("student_created_at");
        if (createdTs != null) {
            s.setCreatedAt(createdTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("student_updated_at");
        if (updatedTs != null) {
            s.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return s;
    }
}
