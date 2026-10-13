package com.flexistudent.dao;

import com.flexistudent.model.SubmissionAnswer;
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
 * Data Access Object for individual dynamic field answers within student submissions.
 */
public class SubmissionAnswerDao {

    private static final Logger LOGGER = LoggerFactory.getLogger(SubmissionAnswerDao.class);

    private static final String SELECT_BASE = """
        SELECT a.answer_id, a.submission_id, a.field_id, a.response_value,
               a.created_at, a.updated_at,
               f.field_name, f.field_label, f.field_type
        FROM student_submission_answers a
        JOIN dynamic_fields f ON a.field_id = f.field_id
        """;

    /**
     * Retrieves all answers for a given submission ID.
     */
    public List<SubmissionAnswer> findBySubmissionId(int submissionId) {
        List<SubmissionAnswer> list = new ArrayList<>();
        String sql = SELECT_BASE + " WHERE a.submission_id = ? ORDER BY f.display_order ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, submissionId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToAnswer(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding answers for submission ID {}: {}", submissionId, e.getMessage());
        }
        return list;
    }

    /**
     * Finds a single answer by submission ID and field ID.
     */
    public SubmissionAnswer findBySubmissionAndField(int submissionId, int fieldId) {
        String sql = SELECT_BASE + " WHERE a.submission_id = ? AND a.field_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, submissionId);
            stmt.setInt(2, fieldId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToAnswer(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding answer for submission {} and field {}: {}", submissionId, fieldId, e.getMessage());
        }
        return null;
    }

    /**
     * Upserts an answer inside a provided transactional connection.
     */
    public boolean saveOrUpdate(SubmissionAnswer answer, Connection conn) throws SQLException {
        if (answer == null || answer.getSubmissionId() == null || answer.getFieldId() == null) {
            return false;
        }
        String sql = """
            INSERT INTO student_submission_answers (submission_id, field_id, response_value)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE response_value = VALUES(response_value), updated_at = CURRENT_TIMESTAMP
            """;
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, answer.getSubmissionId());
            stmt.setInt(2, answer.getFieldId());
            stmt.setString(3, answer.getResponseValue());

            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        answer.setAnswerId(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Saves or updates a list of answers within a transactional connection.
     */
    public int saveAll(int submissionId, List<SubmissionAnswer> answers, Connection conn) throws SQLException {
        if (answers == null || answers.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (SubmissionAnswer a : answers) {
            a.setSubmissionId(submissionId);
            if (saveOrUpdate(a, conn)) {
                count++;
            }
        }
        return count;
    }

    private SubmissionAnswer mapRowToAnswer(ResultSet rs) throws SQLException {
        SubmissionAnswer a = new SubmissionAnswer();
        a.setAnswerId(rs.getInt("answer_id"));
        a.setSubmissionId(rs.getInt("submission_id"));
        a.setFieldId(rs.getInt("field_id"));
        a.setResponseValue(rs.getString("response_value"));

        a.setFieldName(rs.getString("field_name"));
        a.setFieldLabel(rs.getString("field_label"));
        a.setFieldType(FieldType.fromString(rs.getString("field_type")));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            a.setCreatedAt(createdTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            a.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return a;
    }
}
