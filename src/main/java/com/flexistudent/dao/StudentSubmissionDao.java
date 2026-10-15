package com.flexistudent.dao;

import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.SubmissionAnswer;
import com.flexistudent.model.enums.SubmissionStatus;
import com.flexistudent.util.DBConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Student Submissions envelopes and transactional submission processing.
 */
public class StudentSubmissionDao {

    private static final Logger LOGGER = LoggerFactory.getLogger(StudentSubmissionDao.class);
    private final SubmissionAnswerDao answerDao;

    public StudentSubmissionDao() {
        this.answerDao = new SubmissionAnswerDao();
    }

    public StudentSubmissionDao(SubmissionAnswerDao answerDao) {
        this.answerDao = answerDao;
    }

    /**
     * Finds a submission by submission_id.
     */
    public StudentSubmission findById(int submissionId) {
        String sql = "SELECT * FROM student_submissions WHERE submission_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, submissionId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToSubmission(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding submission by ID {}: {}", submissionId, e.getMessage());
        }
        return null;
    }

    /**
     * Finds a submission by ID and eagerly loads all composed answers.
     */
    public StudentSubmission findByIdWithAnswers(int submissionId) {
        StudentSubmission sub = findById(submissionId);
        if (sub != null) {
            List<SubmissionAnswer> answers = answerDao.findBySubmissionId(submissionId);
            sub.setAnswers(answers);
        }
        return sub;
    }

    /**
     * Finds submission envelope by request_id and student_id.
     */
    public StudentSubmission findByRequestAndStudent(int requestId, int studentId) {
        String sql = "SELECT * FROM student_submissions WHERE request_id = ? AND student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, requestId);
            stmt.setInt(2, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToSubmission(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding submission for request {} and student {}: {}", requestId, studentId, e.getMessage());
        }
        return null;
    }

    /**
     * Finds submission envelope by request_id and student_id including all answers.
     */
    public StudentSubmission findByRequestAndStudentWithAnswers(int requestId, int studentId) {
        StudentSubmission sub = findByRequestAndStudent(requestId, studentId);
        if (sub != null) {
            sub.setAnswers(answerDao.findBySubmissionId(sub.getSubmissionId()));
        }
        return sub;
    }

    /**
     * Finds submission by unique receipt_id.
     */
    public StudentSubmission findByReceiptId(String receiptId) {
        if (receiptId == null || receiptId.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT * FROM student_submissions WHERE receipt_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, receiptId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    StudentSubmission sub = mapRowToSubmission(rs);
                    sub.setAnswers(answerDao.findBySubmissionId(sub.getSubmissionId()));
                    return sub;
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error finding submission by receipt ID {}: {}", receiptId, e.getMessage());
        }
        return null;
    }

    /**
     * Lists submissions assigned to a specific student.
     */
    public List<StudentSubmission> findByStudentId(int studentId) {
        List<StudentSubmission> list = new ArrayList<>();
        String sql = "SELECT * FROM student_submissions WHERE student_id = ? ORDER BY assigned_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToSubmission(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error listing submissions for student ID {}: {}", studentId, e.getMessage());
        }
        return list;
    }

    /**
     * Lists all student submissions for a given information request.
     */
    public List<StudentSubmission> findByRequestId(int requestId) {
        List<StudentSubmission> list = new ArrayList<>();
        String sql = "SELECT * FROM student_submissions WHERE request_id = ? ORDER BY submission_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, requestId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToSubmission(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.error("Error listing submissions for request ID {}: {}", requestId, e.getMessage());
        }
        return list;
    }

    /**
     * Lists all student submissions for a given information request and eagerly loads all answers.
     */
    public List<StudentSubmission> findByRequestIdWithAnswers(int requestId) {
        List<StudentSubmission> list = findByRequestId(requestId);
        for (StudentSubmission sub : list) {
            sub.setAnswers(answerDao.findBySubmissionId(sub.getSubmissionId()));
        }
        return list;
    }

    /**
     * Creates an initial assignment envelope (Pending status) for a student.
     */
    public boolean create(StudentSubmission sub) {
        if (sub == null || sub.getRequestId() == null || sub.getStudentId() == null) {
            return false;
        }
        String sql = """
            INSERT INTO student_submissions (request_id, student_id, status, assigned_at)
            VALUES (?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE status = VALUES(status)
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, sub.getRequestId());
            stmt.setInt(2, sub.getStudentId());
            stmt.setString(3, sub.getStatus().getValue());
            stmt.setTimestamp(4, sub.getAssignedAt() != null ? Timestamp.valueOf(sub.getAssignedAt()) : Timestamp.valueOf(LocalDateTime.now()));

            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        sub.setSubmissionId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            LOGGER.error("Error creating assignment for student {} on request {}: {}", sub.getStudentId(), sub.getRequestId(), e.getMessage());
        }
        return false;
    }

    /**
     * Atomically submits responses for an information request across multiple tables:
     * 1. Updates or creates student_submission envelope with status='Completed', submitted_at=NOW(), receipt_id
     * 2. Upserts all answer rows in student_submission_answers
     * 3. Commits transaction, or rolls back entirely if any error occurs.
     */
    public boolean submitWithAnswers(StudentSubmission sub, List<SubmissionAnswer> answers) {
        if (sub == null || sub.getRequestId() == null || sub.getStudentId() == null) {
            return false;
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // Generate receipt ID and set completed status if not already set
            sub.markCompleted();

            // 1. Ensure or update student_submissions envelope
            String subSql = """
                INSERT INTO student_submissions (request_id, student_id, status, assigned_at, submitted_at, receipt_id, is_verified)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    status = VALUES(status),
                    submitted_at = VALUES(submitted_at),
                    receipt_id = COALESCE(student_submissions.receipt_id, VALUES(receipt_id)),
                    updated_at = CURRENT_TIMESTAMP
                """;
            try (PreparedStatement stmt = conn.prepareStatement(subSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, sub.getRequestId());
                stmt.setInt(2, sub.getStudentId());
                stmt.setString(3, sub.getStatus().getValue());
                stmt.setTimestamp(4, sub.getAssignedAt() != null ? Timestamp.valueOf(sub.getAssignedAt()) : Timestamp.valueOf(LocalDateTime.now()));
                stmt.setTimestamp(5, Timestamp.valueOf(sub.getSubmittedAt()));
                stmt.setString(6, sub.getReceiptId());
                stmt.setBoolean(7, sub.isVerified());

                stmt.executeUpdate();
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        sub.setSubmissionId(keys.getInt(1));
                    }
                }
            }

            // Retrieve the resolved submission_id if it was an existing record
            if (sub.getSubmissionId() == null) {
                String findIdSql = "SELECT submission_id FROM student_submissions WHERE request_id = ? AND student_id = ?";
                try (PreparedStatement findStmt = conn.prepareStatement(findIdSql)) {
                    findStmt.setInt(1, sub.getRequestId());
                    findStmt.setInt(2, sub.getStudentId());
                    try (ResultSet rs = findStmt.executeQuery()) {
                        if (rs.next()) {
                            sub.setSubmissionId(rs.getInt(1));
                        }
                    }
                }
            }

            if (sub.getSubmissionId() == null) {
                conn.rollback();
                LOGGER.error("Failed to determine submission_id during atomic submission.");
                return false;
            }

            // 2. Insert all answers atomically
            if (answers != null && !answers.isEmpty()) {
                answerDao.saveAll(sub.getSubmissionId(), answers, conn);
            }

            conn.commit();
            LOGGER.info("Successfully recorded atomic submission ID: {} with receipt: {} for student: {}",
                    sub.getSubmissionId(), sub.getReceiptId(), sub.getStudentId());
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                    LOGGER.warn("Transaction rolled back for submission failure: {}", e.getMessage());
                } catch (SQLException rbEx) {
                    LOGGER.error("Rollback failed: {}", rbEx.getMessage());
                }
            }
            LOGGER.error("Error during atomic submission: {}", e.getMessage());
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
     * Marks a student submission as verified by an administrator.
     */
    public boolean verifySubmission(int submissionId, int verifiedBy) {
        String sql = """
            UPDATE student_submissions
            SET is_verified = TRUE, verified_at = CURRENT_TIMESTAMP, verified_by = ?
            WHERE submission_id = ?
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, verifiedBy);
            stmt.setInt(2, submissionId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error verifying submission ID {}: {}", submissionId, e.getMessage());
        }
        return false;
    }

    /**
     * Updates submission status (e.g. Overdue).
     */
    public boolean updateStatus(int submissionId, SubmissionStatus status) {
        String sql = "UPDATE student_submissions SET status = ? WHERE submission_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status.getValue());
            stmt.setInt(2, submissionId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.error("Error updating status for submission ID {}: {}", submissionId, e.getMessage());
        }
        return false;
    }

    private StudentSubmission mapRowToSubmission(ResultSet rs) throws SQLException {
        StudentSubmission s = new StudentSubmission();
        s.setSubmissionId(rs.getInt("submission_id"));
        s.setRequestId(rs.getInt("request_id"));
        s.setStudentId(rs.getInt("student_id"));
        s.setStatus(SubmissionStatus.fromString(rs.getString("status")));

        Timestamp assignedTs = rs.getTimestamp("assigned_at");
        if (assignedTs != null) {
            s.setAssignedAt(assignedTs.toLocalDateTime());
        }
        Timestamp submittedTs = rs.getTimestamp("submitted_at");
        if (submittedTs != null) {
            s.setSubmittedAt(submittedTs.toLocalDateTime());
        }

        s.setReceiptId(rs.getString("receipt_id"));
        s.setVerified(rs.getBoolean("is_verified"));

        Timestamp verifiedTs = rs.getTimestamp("verified_at");
        if (verifiedTs != null) {
            s.setVerifiedAt(verifiedTs.toLocalDateTime());
        }
        int vBy = rs.getInt("verified_by");
        if (!rs.wasNull()) {
            s.setVerifiedBy(vBy);
        }

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            s.setCreatedAt(createdTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            s.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return s;
    }
}
