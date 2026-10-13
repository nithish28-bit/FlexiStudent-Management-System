package com.flexistudent.dao;

import com.flexistudent.model.AuditLog;
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.SubmissionAnswer;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.FieldType;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.model.enums.SubmissionStatus;
import com.flexistudent.model.enums.UserRole;
import com.flexistudent.util.DBConnection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Integration tests verifying all DAO operations against live MySQL database.
 * Explicit dependency: Live MySQL server running on localhost:3306 with dynamic_student_db.
 */
public class DaoLiveIntegrationTest {

    private static UserDao userDao;
    private static StudentDao studentDao;
    private static InformationRequestDao requestDao;
    private static DynamicFieldDao fieldDao;
    private static StudentSubmissionDao submissionDao;
    private static SubmissionAnswerDao answerDao;
    private static AuditLogDao auditLogDao;

    @BeforeAll
    public static void setup() {
        assumeTrue(DBConnection.isConnectionValid(3), "Skipping integration tests if MySQL is unreachable");
        userDao = new UserDao();
        studentDao = new StudentDao();
        fieldDao = new DynamicFieldDao();
        requestDao = new InformationRequestDao(fieldDao);
        answerDao = new SubmissionAnswerDao();
        submissionDao = new StudentSubmissionDao(answerDao);
        auditLogDao = new AuditLogDao();
    }

    // --- 1. UserDao Tests ---

    @Test
    @DisplayName("UserDao: Find by username and identifier")
    public void testUserLookups() {
        User admin = userDao.findByUsername("admin");
        assertNotNull(admin, "Admin user must exist in seeded DB");
        assertEquals("admin", admin.getUsername());
        assertEquals(UserRole.ADMIN, admin.getRole());
        assertTrue(admin.isAdmin());

        User studentUser = userDao.findByUsernameOrEmail("aarav.sharma@college.edu");
        assertNotNull(studentUser);
        assertEquals("21cs001", studentUser.getUsername());
        assertTrue(studentUser.isStudent());

        // Not-found results
        assertNull(userDao.findByUsername("non_existent_user_9999"));
        assertNull(userDao.findByEmail("non_existent@example.com"));

        // Invalid inputs
        assertNull(userDao.findByUsername(null));
        assertNull(userDao.findByUsername("   "));
        assertNull(userDao.findByEmail(null));
    }

    // --- 2. StudentDao Tests ---

    @Test
    @DisplayName("StudentDao: Find student profile by register number and department")
    public void testStudentLookups() {
        Student student = studentDao.findByRegisterNumber("21CS001");
        assertNotNull(student);
        assertEquals("Aarav Sharma", student.getFullName());
        assertEquals("CSE", student.getDepartment());
        assertEquals(4, student.getYearOfStudy());

        List<Student> cseStudents = studentDao.findByDepartment("CSE");
        assertFalse(cseStudents.isEmpty());
        assertTrue(cseStudents.stream().anyMatch(s -> s.getRegisterNumber().equals("21CS001")));

        // Not-found
        assertNull(studentDao.findByRegisterNumber("INVALID_REG_999"));
        assertNull(studentDao.findById(99999));
    }

    // --- 3. DynamicFieldDao & InformationRequestDao Tests ---

    @Test
    @DisplayName("InformationRequestDao: Retrieve request eagerly with composed dynamic fields")
    public void testFindRequestWithFields() {
        InformationRequest req = requestDao.findByIdWithFields(1);
        assertNotNull(req);
        assertEquals("Hostel Room Allocation Form", req.getTitle());
        assertEquals(RequestStatus.PUBLISHED, req.getStatus());

        List<DynamicField> fields = req.getFields();
        assertEquals(4, fields.size(), "Request 1 must contain 4 dynamic fields");

        DynamicField roomField = fields.stream()
                .filter(f -> f.getFieldName().equals("room_type"))
                .findFirst().orElse(null);
        assertNotNull(roomField);
        assertEquals(FieldType.SELECT, roomField.getFieldType());
        assertFalse(roomField.getOptions().isEmpty());
    }

    @Test
    @DisplayName("InformationRequestDao: Filter requests by status and department")
    public void testFilterRequests() {
        List<InformationRequest> published = requestDao.findByFilters(RequestStatus.PUBLISHED, "CSE", "2025-2026");
        assertFalse(published.isEmpty());

        List<InformationRequest> closed = requestDao.findByFilters(RequestStatus.CLOSED, "All", null);
        assertFalse(closed.isEmpty());
        assertTrue(closed.stream().allMatch(r -> r.getStatus() == RequestStatus.CLOSED));
    }

    @Test
    @DisplayName("InformationRequestDao: Transactional atomic request creation with dynamic fields")
    public void testCreateRequestWithFieldsTransaction() {
        InformationRequest newReq = new InformationRequest();
        newReq.setTitle("Test Transactional Survey");
        newReq.setDescription("A survey created by integration test");
        newReq.setDepartment("CSE");
        newReq.setAcademicYear("2025-2026");
        newReq.setTargetGroup("All Students");
        newReq.setCategory("General");
        newReq.setDeadline(LocalDateTime.now().plusDays(10));
        newReq.setStatus(RequestStatus.DRAFT);
        newReq.setCreatedBy(1); // Admin

        DynamicField f1 = new DynamicField(null, null, "feedback_text", "Your Feedback", FieldType.TEXTAREA, true, 1);
        DynamicField f2 = new DynamicField(null, null, "rating_score", "Rating (1-10)", FieldType.NUMBER, true, 2);
        newReq.addField(f1);
        newReq.addField(f2);

        boolean created = requestDao.createWithFields(newReq);
        assertTrue(created, "Request with fields should be created atomically");
        assertNotNull(newReq.getRequestId());

        // Verify persisted fields
        InformationRequest fetched = requestDao.findByIdWithFields(newReq.getRequestId());
        assertNotNull(fetched);
        assertEquals(2, fetched.getFields().size());

        // Clean up test request (cascades to dynamic fields)
        boolean deleted = requestDao.delete(newReq.getRequestId());
        assertTrue(deleted);
    }

    // --- 4. StudentSubmissionDao & SubmissionAnswerDao Tests ---

    @Test
    @DisplayName("StudentSubmissionDao: Retrieve submission with answers by receipt ID")
    public void testFindSubmissionByReceipt() {
        StudentSubmission sub = submissionDao.findByReceiptId("RCP-20261002-A1B2");
        assertNotNull(sub);
        assertEquals(SubmissionStatus.COMPLETED, sub.getStatus());
        assertTrue(sub.isVerified());

        List<SubmissionAnswer> answers = sub.getAnswers();
        assertEquals(4, answers.size());

        Map<String, String> answersMap = sub.getAnswersMap();
        assertEquals("Double Occupancy Non-AC", answersMap.get("room_type"));
        assertEquals("Vegetarian", answersMap.get("mess_type"));
    }

    @Test
    @DisplayName("StudentSubmissionDao: Atomic submission with answers transaction and rollback verification")
    public void testSubmitWithAnswersTransaction() {
        // Use student 4 (Priya Patel, studentId=4) on request 4 (Sports Day)
        StudentSubmission sub = new StudentSubmission();
        sub.setRequestId(4);
        sub.setStudentId(4);

        SubmissionAnswer a1 = new SubmissionAnswer(null, 17, "100m Sprint");
        SubmissionAnswer a2 = new SubmissionAnswer(null, 18, "M");
        SubmissionAnswer a3 = new SubmissionAnswer(null, 19, "B+");

        boolean submitted = submissionDao.submitWithAnswers(sub, List.of(a1, a2, a3));
        assertTrue(submitted, "Atomic submission should commit successfully");
        assertNotNull(sub.getSubmissionId());
        assertNotNull(sub.getReceiptId());
        assertTrue(sub.getReceiptId().startsWith("RCP-"));

        // Verify answers persisted
        StudentSubmission fetched = submissionDao.findByIdWithAnswers(sub.getSubmissionId());
        assertNotNull(fetched);
        assertEquals(SubmissionStatus.COMPLETED, fetched.getStatus());
        assertEquals(3, fetched.getAnswers().size());

        // Test verify submission
        boolean verified = submissionDao.verifySubmission(sub.getSubmissionId(), 1);
        assertTrue(verified);
        StudentSubmission verifiedSub = submissionDao.findById(sub.getSubmissionId());
        assertTrue(verifiedSub.isVerified());
    }

    @Test
    @DisplayName("StudentSubmissionDao: Transaction rollback on failure")
    public void testSubmissionTransactionRollbackOnInvalidField() {
        StudentSubmission sub = new StudentSubmission();
        sub.setRequestId(1);
        sub.setStudentId(7); // Aditya Nair

        // Answer with invalid foreign key field_id (999999 does not exist)
        SubmissionAnswer badAnswer = new SubmissionAnswer(null, 999999, "Invalid");

        boolean result = submissionDao.submitWithAnswers(sub, List.of(badAnswer));
        assertFalse(result, "Submission with invalid foreign key answer must fail and rollback");

        // Verify no orphan answers were saved
        if (sub.getSubmissionId() != null) {
            List<SubmissionAnswer> answers = answerDao.findBySubmissionId(sub.getSubmissionId());
            assertTrue(answers.isEmpty(), "No answers should be saved when transaction rolls back");
        }
    }

    // --- 5. AuditLogDao Tests ---

    @Test
    @DisplayName("AuditLogDao: Record and retrieve audit events")
    public void testAuditLogging() {
        boolean logged = auditLogDao.log(1, "TEST_ACTION", "system", 100, "Automated test audit log entry", "127.0.0.1");
        assertTrue(logged);

        List<AuditLog> recent = auditLogDao.findRecent(10);
        assertFalse(recent.isEmpty());
        assertTrue(recent.stream().anyMatch(a -> "TEST_ACTION".equals(a.getAction())));
    }
}
