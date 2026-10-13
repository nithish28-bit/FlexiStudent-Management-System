package com.flexistudent.dao;

import com.flexistudent.model.Admin;
import com.flexistudent.model.Student;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.UserRole;
import com.flexistudent.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for User authentication and credential management.
 */
public class UserDao {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserDao.class);

    /**
     * Finds a user by primary key user_id.
     */
    public User findById(int userId) {
        String sql = "SELECT * FROM app_users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding user by ID {}: {}", userId, e.getMessage());
        }
        return null;
    }

    /**
     * Finds a user by unique username.
     */
    public User findByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT * FROM app_users WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding user by username {}: {}", username, e.getMessage());
        }
        return null;
    }

    /**
     * Finds a user by unique email address.
     */
    public User findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT * FROM app_users WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding user by email {}: {}", email, e.getMessage());
        }
        return null;
    }

    /**
     * Finds a user by either username or email (common for login forms).
     */
    public User findByUsernameOrEmail(String identifier) {
        if (identifier == null || identifier.trim().isEmpty()) {
            return null;
        }
        String trimmed = identifier.trim();
        String sql = "SELECT * FROM app_users WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, trimmed);
            stmt.setString(2, trimmed);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding user by identifier {}: {}", identifier, e.getMessage());
        }
        return null;
    }

    /**
     * Creates a new user in app_users table.
     */
    public boolean create(User user) {
        if (user == null || user.getUsername() == null || user.getPasswordHash() == null) {
            return false;
        }
        String sql = "INSERT INTO app_users (username, password_hash, role, email, is_active) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPasswordHash());
            stmt.setString(3, user.getRole().getValue());
            stmt.setString(4, user.getEmail());
            stmt.setBoolean(5, user.isActive());

            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        user.setUserId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            LOGGER.error("Error creating user {}: {}", user.getUsername(), e.getMessage());
        }
        return false;
    }

    /**
     * Updates user details (email, active status).
     */
    public boolean update(User user) {
        if (user == null || user.getUserId() == null) {
            return false;
        }
        String sql = "UPDATE app_users SET email = ?, is_active = ?, role = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, user.getEmail());
            stmt.setBoolean(2, user.isActive());
            stmt.setString(3, user.getRole().getValue());
            stmt.setInt(4, user.getUserId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error updating user ID {}: {}", user.getUserId(), e.getMessage());
        }
        return false;
    }

    /**
     * Updates a user's password hash securely.
     */
    public boolean updatePassword(int userId, String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.trim().isEmpty()) {
            return false;
        }
        String sql = "UPDATE app_users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newPasswordHash);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error updating password for user ID {}: {}", userId, e.getMessage());
        }
        return false;
    }

    /**
     * Lists all users.
     */
    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM app_users ORDER BY user_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRowToUser(rs));
            }
        } catch (SQLException e) {
            LOGGER.error("Error listing all users: {}", e.getMessage());
        }
        return list;
    }

    /**
     * Deletes a user by ID. Cascades to students table if student role.
     */
    public boolean delete(int userId) {
        String sql = "DELETE FROM app_users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error deleting user ID {}: {}", userId, e.getMessage());
        }
        return false;
    }

    private User mapRowToUser(ResultSet rs) throws SQLException {
        UserRole role = UserRole.fromString(rs.getString("role"));
        User user;
        if (role == UserRole.ADMIN) {
            user = new Admin();
        } else {
            user = new Student();
        }
        user.setUserId(rs.getInt("user_id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(role);
        user.setEmail(rs.getString("email"));
        user.setActive(rs.getBoolean("is_active"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            user.setCreatedAt(createdTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            user.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return user;
    }
}
