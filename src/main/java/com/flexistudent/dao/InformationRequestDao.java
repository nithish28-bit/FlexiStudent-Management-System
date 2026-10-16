package com.flexistudent.dao;

import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.enums.RequestStatus;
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
 * Data Access Object for Information Request envelopes and form containers.
 */
public class InformationRequestDao {

    private static final Logger LOGGER = LoggerFactory.getLogger(InformationRequestDao.class);
    private final DynamicFieldDao fieldDao;

    public InformationRequestDao() {
        this.fieldDao = new DynamicFieldDao();
    }

    public InformationRequestDao(DynamicFieldDao fieldDao) {
        this.fieldDao = fieldDao;
    }

    /**
     * Finds request by ID without loading child fields.
     */
    public InformationRequest findById(int requestId) {
        String sql = "SELECT * FROM information_requests WHERE request_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, requestId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToRequest(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding request ID {}: {}", requestId, e.getMessage());
        }
        return null;
    }

    /**
     * Finds request by ID and eagerly loads all composed dynamic fields.
     */
    public InformationRequest findByIdWithFields(int requestId) {
        InformationRequest req = findById(requestId);
        if (req != null) {
            List<DynamicField> fields = fieldDao.findByRequestId(requestId);
            req.setFields(fields);
        }
        return req;
    }

    /**
     * Lists all information requests ordered by creation date descending.
     */
    public List<InformationRequest> findAll() {
        List<InformationRequest> list = new ArrayList<>();
        String sql = "SELECT * FROM information_requests ORDER BY created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRowToRequest(rs));
            }
        } catch (SQLException e) {
            LOGGER.error("Error listing all requests: {}", e.getMessage());
        }
        return list;
    }

    /**
     * Lists all information requests eagerly loading child dynamic fields.
     */
    public List<InformationRequest> findAllWithFields() {
        List<InformationRequest> list = findAll();
        for (InformationRequest req : list) {
            req.setFields(fieldDao.findByRequestId(req.getRequestId()));
        }
        return list;
    }

    /**
     * Filters requests by status, department, and academic year.
     */
    public List<InformationRequest> findByFilters(RequestStatus status, String department, String academicYear) {
        List<InformationRequest> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM information_requests WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.getValue());
        }
        if (department != null && !department.trim().isEmpty() && !department.equalsIgnoreCase("All")) {
            sql.append(" AND (department = ? OR department = 'All')");
            params.add(department.trim());
        }
        if (academicYear != null && !academicYear.trim().isEmpty() && !academicYear.equalsIgnoreCase("All")) {
            sql.append(" AND (academic_year = ? OR academic_year = 'All')");
            params.add(academicYear.trim());
        }
        sql.append(" ORDER BY deadline ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    InformationRequest req = mapRowToRequest(rs);
                    req.setFields(fieldDao.findByRequestId(req.getRequestId()));
                    list.add(req);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error filtering requests: {}", e.getMessage());
        }
        return list;
    }

    /**
     * Finds active published requests applicable to a specific student.
     */
    public List<InformationRequest> findOpenRequestsForStudent(int studentId, String department, int yearOfStudy) {
        List<InformationRequest> list = new ArrayList<>();
        String sql = """
            SELECT DISTINCT r.* FROM information_requests r
            LEFT JOIN student_submissions s ON r.request_id = s.request_id AND s.student_id = ?
            WHERE r.status = 'Published'
              AND r.deadline > NOW()
            ORDER BY r.deadline ASC
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    InformationRequest req = mapRowToRequest(rs);
                    req.setFields(fieldDao.findByRequestId(req.getRequestId()));
                    if (req.isApplicableTo(department, yearOfStudy)) {
                        list.add(req);
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding open requests for student ID {}: {}", studentId, e.getMessage());
        }
        return list;
    }

    /**
     * Creates a request without dynamic fields.
     */
    public boolean create(InformationRequest req) {
        String sql = """
            INSERT INTO information_requests (title, description, department, academic_year, target_group, category, deadline, status, created_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setRequestParameters(stmt, req);
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        req.setRequestId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            LOGGER.error("Error creating information request {}: {}", req.getTitle(), e.getMessage());
        }
        return false;
    }

    /**
     * Atomically creates an Information Request along with all its Dynamic Fields in a single transaction.
     * Rolls back on any failure.
     */
    public boolean createWithFields(InformationRequest req) {
        if (req == null) {
            return false;
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Insert parent request
            String reqSql = """
                INSERT INTO information_requests (title, description, department, academic_year, target_group, category, deadline, status, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            try (PreparedStatement stmt = conn.prepareStatement(reqSql, Statement.RETURN_GENERATED_KEYS)) {
                setRequestParameters(stmt, req);
                int affected = stmt.executeUpdate();
                if (affected == 0) {
                    conn.rollback();
                    return false;
                }
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        req.setRequestId(keys.getInt(1));
                    }
                }
            }

            // 2. Insert composed dynamic fields
            List<DynamicField> fields = req.getFields();
            if (fields != null && !fields.isEmpty()) {
                fieldDao.saveAll(req.getRequestId(), fields, conn);
            }

            conn.commit();
            LOGGER.info("Successfully created InformationRequest '{}' (ID: {}) with {} dynamic fields.",
                    req.getTitle(), req.getRequestId(), fields != null ? fields.size() : 0);
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                    LOGGER.warn("Transaction rolled back for request creation failure: {}", e.getMessage());
                } catch (SQLException rbEx) {
                    LOGGER.error("Rollback failed: {}", rbEx.getMessage());
                }
            }
            LOGGER.error("Error creating request with fields: {}", e.getMessage());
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
     * Updates an existing request header.
     */
    public boolean update(InformationRequest req) {
        if (req == null || req.getRequestId() == null) {
            return false;
        }
        String sql = """
            UPDATE information_requests
            SET title = ?, description = ?, department = ?, academic_year = ?,
                target_group = ?, category = ?, deadline = ?, status = ?
            WHERE request_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, req.getTitle());
            stmt.setString(2, req.getDescription());
            stmt.setString(3, req.getDepartment());
            stmt.setString(4, req.getAcademicYear());
            stmt.setString(5, req.getTargetGroup());
            stmt.setString(6, req.getCategory());
            stmt.setTimestamp(7, req.getDeadline() != null ? Timestamp.valueOf(req.getDeadline()) : null);
            stmt.setString(8, req.getStatus().getValue());
            stmt.setInt(9, req.getRequestId());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error updating request ID {}: {}", req.getRequestId(), e.getMessage());
        }
        return false;
    }

    /**
     * Atomically updates an existing request envelope and replaces its dynamic fields in a transaction.
     */
    public boolean updateWithFields(InformationRequest req, List<DynamicField> fields) {
        if (req == null || req.getRequestId() == null) {
            return false;
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Update request envelope
            String sql = """
                UPDATE information_requests
                SET title = ?, description = ?, department = ?, academic_year = ?,
                    target_group = ?, category = ?, deadline = ?, status = ?
                WHERE request_id = ?
                """;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, req.getTitle());
                stmt.setString(2, req.getDescription());
                stmt.setString(3, req.getDepartment());
                stmt.setString(4, req.getAcademicYear());
                stmt.setString(5, req.getTargetGroup());
                stmt.setString(6, req.getCategory());
                stmt.setTimestamp(7, req.getDeadline() != null ? Timestamp.valueOf(req.getDeadline()) : null);
                stmt.setString(8, req.getStatus() != null ? req.getStatus().getValue() : RequestStatus.DRAFT.getValue());
                stmt.setInt(9, req.getRequestId());

                int affected = stmt.executeUpdate();
                if (affected == 0) {
                    conn.rollback();
                    return false;
                }
            }

            // 2. Remove existing dynamic fields for this request
            String deleteFieldsSql = "DELETE FROM dynamic_fields WHERE request_id = ?";
            try (PreparedStatement delStmt = conn.prepareStatement(deleteFieldsSql)) {
                delStmt.setInt(1, req.getRequestId());
                delStmt.executeUpdate();
            }

            // 3. Insert new dynamic fields
            if (fields != null && !fields.isEmpty()) {
                fieldDao.saveAll(req.getRequestId(), fields, conn);
            }

            conn.commit();
            LOGGER.info("Successfully updated InformationRequest ID: {} with {} fields",
                    req.getRequestId(), fields != null ? fields.size() : 0);
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                    LOGGER.warn("Transaction rolled back for request update failure: {}", e.getMessage());
                } catch (SQLException rbEx) {
                    LOGGER.error("Rollback failed: {}", rbEx.getMessage());
                }
            }
            LOGGER.error("Error updating request with fields: {}", e.getMessage());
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
     * Updates status directly (e.g. Published or Closed).
     */
    public boolean updateStatus(int requestId, RequestStatus newStatus) {
        String sql = "UPDATE information_requests SET status = ? WHERE request_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newStatus.getValue());
            stmt.setInt(2, requestId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error updating status for request ID {}: {}", requestId, e.getMessage());
        }
        return false;
    }

    /**
     * Deletes a request by ID. Cascades to dynamic fields and submissions.
     */
    public boolean delete(int requestId) {
        String sql = "DELETE FROM information_requests WHERE request_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, requestId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error deleting request ID {}: {}", requestId, e.getMessage());
        }
        return false;
    }

    private void setRequestParameters(PreparedStatement stmt, InformationRequest req) throws SQLException {
        stmt.setString(1, req.getTitle());
        stmt.setString(2, req.getDescription());
        stmt.setString(3, req.getDepartment());
        stmt.setString(4, req.getAcademicYear());
        stmt.setString(5, req.getTargetGroup());
        stmt.setString(6, req.getCategory());
        stmt.setTimestamp(7, req.getDeadline() != null ? Timestamp.valueOf(req.getDeadline()) : null);
        stmt.setString(8, req.getStatus() != null ? req.getStatus().getValue() : RequestStatus.DRAFT.getValue());
        stmt.setInt(9, req.getCreatedBy());
    }

    private InformationRequest mapRowToRequest(ResultSet rs) throws SQLException {
        InformationRequest r = new InformationRequest();
        r.setRequestId(rs.getInt("request_id"));
        r.setTitle(rs.getString("title"));
        r.setDescription(rs.getString("description"));
        r.setDepartment(rs.getString("department"));
        r.setAcademicYear(rs.getString("academic_year"));
        r.setTargetGroup(rs.getString("target_group"));
        r.setCategory(rs.getString("category"));

        Timestamp deadlineTs = rs.getTimestamp("deadline");
        if (deadlineTs != null) {
            r.setDeadline(deadlineTs.toLocalDateTime());
        }

        r.setStatus(RequestStatus.fromString(rs.getString("status")));
        r.setCreatedBy(rs.getInt("created_by"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            r.setCreatedAt(createdTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            r.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return r;
    }
}
