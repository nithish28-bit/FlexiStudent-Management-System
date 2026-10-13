package com.flexistudent.dao;

import com.flexistudent.model.DynamicField;
import com.flexistudent.model.enums.FieldType;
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
 * Data Access Object for Dynamic Fields belonging to Information Requests.
 */
public class DynamicFieldDao {

    private static final Logger LOGGER = LoggerFactory.getLogger(DynamicFieldDao.class);

    /**
     * Finds a dynamic field by primary key field_id.
     */
    public DynamicField findById(int fieldId) {
        String sql = "SELECT * FROM dynamic_fields WHERE field_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fieldId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToField(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding dynamic field by ID {}: {}", fieldId, e.getMessage());
        }
        return null;
    }

    /**
     * Finds all dynamic fields for an information request ordered by display_order.
     */
    public List<DynamicField> findByRequestId(int requestId) {
        List<DynamicField> list = new ArrayList<>();
        String sql = "SELECT * FROM dynamic_fields WHERE request_id = ? ORDER BY display_order ASC, field_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, requestId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToField(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding dynamic fields for request ID {}: {}", requestId, e.getMessage());
        }
        return list;
    }

    /**
     * Creates a single dynamic field.
     */
    public boolean create(DynamicField field) {
        try (Connection conn = DBConnection.getConnection()) {
            return create(field, conn);
        } catch (SQLException e) {
            LOGGER.error("Error acquiring connection to create field: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Creates a dynamic field within a given transactional Connection.
     */
    public boolean create(DynamicField field, Connection conn) throws SQLException {
        if (field == null || field.getRequestId() == null) {
            return false;
        }
        String sql = """
            INSERT INTO dynamic_fields (request_id, field_name, field_label, field_type, placeholder, is_required, options_json, help_text, display_order)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, field.getRequestId());
            stmt.setString(2, field.getFieldName());
            stmt.setString(3, field.getFieldLabel());
            stmt.setString(4, field.getFieldType().getValue());
            stmt.setString(5, field.getPlaceholder());
            stmt.setBoolean(6, field.isRequired());
            stmt.setString(7, field.getOptionsJson());
            stmt.setString(8, field.getHelpText());
            stmt.setInt(9, field.getDisplayOrder());

            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        field.setFieldId(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Saves a collection of dynamic fields inside an existing transaction.
     */
    public int saveAll(int requestId, List<DynamicField> fields, Connection conn) throws SQLException {
        if (fields == null || fields.isEmpty()) {
            return 0;
        }
        int count = 0;
        int order = 1;
        for (DynamicField f : fields) {
            f.setRequestId(requestId);
            if (f.getDisplayOrder() <= 0) {
                f.setDisplayOrder(order++);
            }
            if (create(f, conn)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Updates an existing dynamic field.
     */
    public boolean update(DynamicField field) {
        if (field == null || field.getFieldId() == null) {
            return false;
        }
        String sql = """
            UPDATE dynamic_fields
            SET field_name = ?, field_label = ?, field_type = ?, placeholder = ?,
                is_required = ?, options_json = ?, help_text = ?, display_order = ?
            WHERE field_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, field.getFieldName());
            stmt.setString(2, field.getFieldLabel());
            stmt.setString(3, field.getFieldType().getValue());
            stmt.setString(4, field.getPlaceholder());
            stmt.setBoolean(5, field.isRequired());
            stmt.setString(6, field.getOptionsJson());
            stmt.setString(7, field.getHelpText());
            stmt.setInt(8, field.getDisplayOrder());
            stmt.setInt(9, field.getFieldId());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error updating dynamic field ID {}: {}", field.getFieldId(), e.getMessage());
        }
        return false;
    }

    /**
     * Deletes a dynamic field by ID.
     */
    public boolean delete(int fieldId) {
        String sql = "DELETE FROM dynamic_fields WHERE field_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fieldId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error deleting dynamic field ID {}: {}", fieldId, e.getMessage());
        }
        return false;
    }

    /**
     * Deletes all fields belonging to a request ID.
     */
    public boolean deleteByRequestId(int requestId) {
        String sql = "DELETE FROM dynamic_fields WHERE request_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, requestId);
            return stmt.executeUpdate() >= 0;
        } catch (SQLException e) {
            LOGGER.error("Error deleting dynamic fields for request ID {}: {}", requestId, e.getMessage());
        }
        return false;
    }

    private DynamicField mapRowToField(ResultSet rs) throws SQLException {
        DynamicField f = new DynamicField();
        f.setFieldId(rs.getInt("field_id"));
        f.setRequestId(rs.getInt("request_id"));
        f.setFieldName(rs.getString("field_name"));
        f.setFieldLabel(rs.getString("field_label"));
        f.setFieldType(FieldType.fromString(rs.getString("field_type")));
        f.setPlaceholder(rs.getString("placeholder"));
        f.setRequired(rs.getBoolean("is_required"));
        f.setOptionsJson(rs.getString("options_json"));
        f.setHelpText(rs.getString("help_text"));
        f.setDisplayOrder(rs.getInt("display_order"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            f.setCreatedAt(createdTs.toLocalDateTime());
        }
        return f;
    }
}
