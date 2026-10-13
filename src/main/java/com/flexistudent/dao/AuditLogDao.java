package com.flexistudent.dao;

import com.flexistudent.model.AuditLog;
import com.flexistudent.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for security, administrative, and data audit logs.
 */
public class AuditLogDao {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditLogDao.class);

    /**
     * Inserts an audit log record.
     */
    public boolean log(AuditLog log) {
        if (log == null || log.getAction() == null || log.getEntityType() == null) {
            return false;
        }
        String sql = """
            INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (log.getUserId() != null) {
                stmt.setInt(1, log.getUserId());
            } else {
                stmt.setNull(1, Types.INTEGER);
            }
            stmt.setString(2, log.getAction());
            stmt.setString(3, log.getEntityType());
            if (log.getEntityId() != null) {
                stmt.setInt(4, log.getEntityId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            stmt.setString(5, log.getDetails());
            stmt.setString(6, log.getIpAddress());

            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        log.setLogId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            LOGGER.error("Error creating audit log: {}", e.getMessage());
        }
        return false;
    }

    /**
     * Convenience method to record an audit action.
     */
    public boolean log(Integer userId, String action, String entityType, Integer entityId, String details, String ipAddress) {
        return log(new AuditLog(userId, action, entityType, entityId, details, ipAddress));
    }

    /**
     * Retrieves the most recent audit logs up to the specified limit.
     */
    public List<AuditLog> findRecent(int limit) {
        List<AuditLog> list = new ArrayList<>();
        int safeLimit = Math.max(1, Math.min(limit, 500));
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC, log_id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, safeLimit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAudit(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error listing recent audit logs: {}", e.getMessage());
        }
        return list;
    }

    /**
     * Finds audit logs created by a specific user.
     */
    public List<AuditLog> findByUserId(int userId) {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT * FROM audit_logs WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAudit(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding audit logs for user ID {}: {}", userId, e.getMessage());
        }
        return list;
    }

    private AuditLog mapRowToAudit(ResultSet rs) throws SQLException {
        AuditLog a = new AuditLog();
        a.setLogId(rs.getInt("log_id"));

        int uId = rs.getInt("user_id");
        if (!rs.wasNull()) {
            a.setUserId(uId);
        }

        a.setAction(rs.getString("action"));
        a.setEntityType(rs.getString("entity_type"));

        int eId = rs.getInt("entity_id");
        if (!rs.wasNull()) {
            a.setEntityId(eId);
        }

        a.setDetails(rs.getString("details"));
        a.setIpAddress(rs.getString("ip_address"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            a.setCreatedAt(ts.toLocalDateTime());
        }
        return a;
    }
}
