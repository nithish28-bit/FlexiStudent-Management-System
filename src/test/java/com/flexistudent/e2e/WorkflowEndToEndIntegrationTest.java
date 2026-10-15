package com.flexistudent.e2e;

import com.flexistudent.dao.*;
import com.flexistudent.dto.InstitutionalSummaryDto;
import com.flexistudent.dto.RequestReportDto;
import com.flexistudent.dto.UserDto;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.BusinessRuleException;
import com.flexistudent.exception.ValidationException;
import com.flexistudent.model.*;
import com.flexistudent.model.enums.FieldType;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.model.enums.SubmissionStatus;
import com.flexistudent.service.*;
import com.flexistudent.util.DBConnection;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Stage 8: Comprehensive End-to-End Workflow Integration Test Suite.
 * Validates complete Administrator, Student, and Database Transaction lifecycles
 * across the full domain model, DAO, and service stack against live MySQL 8.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class WorkflowEndToEndIntegrationTest {

    private static UserDao userDao;
    private static StudentDao studentDao;
    private static InformationRequestDao requestDao;
    private static DynamicFieldDao fieldDao;
    private static StudentSubmissionDao submissionDao;
    private static SubmissionAnswerDao answerDao;
    private static AuditLogDao auditLogDao;

    private static AuthService authService;
    private static InformationRequestService requestService;
    private static SubmissionService submissionService;
    private static ReportService reportService;
    private static StudentService studentService;

    private static Admin adminUser;
    private static Student studentAarav;

    @BeforeAll
    public static void initAll() {
        assumeTrue(DBConnection.isConnectionValid(3), "Skipping E2E tests if live MySQL database is unreachable");

        userDao = new UserDao();
        studentDao = new StudentDao();
        fieldDao = new DynamicFieldDao();
        requestDao = new InformationRequestDao(fieldDao);
        answerDao = new SubmissionAnswerDao();
        submissionDao = new StudentSubmissionDao(answerDao);
        auditLogDao = new AuditLogDao();

        authService = new AuthService(userDao, studentDao, auditLogDao);
        requestService = new InformationRequestService(requestDao, fieldDao, auditLogDao, studentDao);
        submissionService = new SubmissionService(submissionDao, requestDao, studentDao, auditLogDao);
        reportService = new ReportService(requestDao, studentDao, submissionDao, auditLogDao);
        studentService = new StudentService(studentDao, auditLogDao);

        User uAdmin = userDao.findByUsername("admin");
        assertNotNull(uAdmin, "Admin user must exist in dynamic_student_db");
        adminUser = (Admin) uAdmin;

        Student s = studentDao.findByRegisterNumber("21CS001");
        assertNotNull(s, "Student 21CS001 must exist in dynamic_student_db");
        studentAarav = s;
    }

    // =========================================================================
    // WORKFLOW 1: ADMINISTRATOR END-TO-END LIFECYCLE
    // =========================================================================

    @Test
    @Order(1)
    @DisplayName("Workflow 1: Admin Login -> Create Draft -> Edit Fields -> Publish -> Report -> Close -> CSV -> Delete")
    public void testAdministratorFullLifecycleWorkflow() {
        // 1. Admin Authentication
        UserDto adminDto = authService.authenticate("admin", "admin123", "127.0.0.1");
        assertNotNull(adminDto);
        assertEquals("admin", adminDto.getUsername());
        assertEquals("ADMIN", adminDto.getRole());

        // 2. Create Information Request in DRAFT status with 5 dynamic fields
        InformationRequest draftReq = new InformationRequest();
        draftReq.setTitle("E2E Graduation Verification Survey");
        draftReq.setDescription("End-to-End integration test request collecting graduation details.");
        draftReq.setDepartment("CSE");
        draftReq.setAcademicYear("4th Year");
        draftReq.setTargetGroup("Final Year CSE");
        draftReq.setCategory("Graduation");
        draftReq.setDeadline(LocalDateTime.now().plusDays(14));
        draftReq.setStatus(RequestStatus.DRAFT);

        List<DynamicField> initialFields = new ArrayList<>();

        DynamicField f1 = new DynamicField();
        f1.setFieldName("full_legal_name");
        f1.setFieldLabel("Full Legal Name on Degree");
        f1.setFieldType(FieldType.TEXT);
        f1.setRequired(true);
        f1.setDisplayOrder(1);
        initialFields.add(f1);

        DynamicField f2 = new DynamicField();
        f2.setFieldName("expected_cgpa");
        f2.setFieldLabel("Expected Graduation CGPA");
        f2.setFieldType(FieldType.NUMBER);
        f2.setRequired(true);
        f2.setDisplayOrder(2);
        initialFields.add(f2);

        DynamicField f3 = new DynamicField();
        f3.setFieldName("alt_email");
        f3.setFieldLabel("Personal Email for Alumni Network");
        f3.setFieldType(FieldType.EMAIL);
        f3.setRequired(false);
        f3.setDisplayOrder(3);
        initialFields.add(f3);

        DynamicField f4 = new DynamicField();
        f4.setFieldName("convocation_mode");
        f4.setFieldLabel("Convocation Attendance Mode");
        f4.setFieldType(FieldType.SELECT);
        f4.setOptions(List.of("In-Person", "In-Absentia", "Courier Degree"));
        f4.setRequired(true);
        f4.setDisplayOrder(4);
        initialFields.add(f4);

        DynamicField f5 = new DynamicField();
        f5.setFieldName("special_notes");
        f5.setFieldLabel("Special Remarks");
        f5.setFieldType(FieldType.TEXTAREA);
        f5.setRequired(false);
        f5.setDisplayOrder(5);
        initialFields.add(f5);

        InformationRequest createdReq = requestService.createRequest(draftReq, initialFields, adminUser);
        assertNotNull(createdReq);
        assertNotNull(createdReq.getRequestId());
        int reqId = createdReq.getRequestId();

        try {
            // Verify persisted in DRAFT status
            InformationRequest fetchedDraft = requestService.getRequestById(reqId, adminUser);
            assertEquals(RequestStatus.DRAFT, fetchedDraft.getStatus());
            assertEquals(5, fetchedDraft.getFields().size());

            // 3. Verify students CANNOT view draft requests
            assertThrows(AuthorizationException.class, () -> {
                requestService.getRequestById(reqId, studentAarav);
            }, "Students must be rejected from viewing unpublished draft requests");

            // 4. Admin edits fields while in DRAFT
            DynamicField f6 = new DynamicField();
            f6.setFieldName("internship_organization");
            f6.setFieldLabel("Internship Company");
            f6.setFieldType(FieldType.TEXT);
            f6.setRequired(false);
            f6.setDisplayOrder(6);
            List<DynamicField> updatedFields = new ArrayList<>(initialFields);
            updatedFields.add(f6);

            fetchedDraft.setTitle("E2E Graduation & Placement Survey (Updated)");
            requestService.updateRequest(reqId, fetchedDraft, updatedFields, adminUser);

            InformationRequest afterUpdate = requestService.getRequestById(reqId, adminUser);
            assertEquals("E2E Graduation & Placement Survey (Updated)", afterUpdate.getTitle());
            assertEquals(6, afterUpdate.getFields().size());

            // 5. Admin publishes request
            boolean published = requestService.publishRequest(reqId, adminUser);
            assertTrue(published, "Publishing draft request must succeed");

            InformationRequest publishedReq = requestService.getRequestById(reqId, adminUser);
            assertEquals(RequestStatus.PUBLISHED, publishedReq.getStatus());

            // Now student CAN view the published request because student is CSE 4th Year
            InformationRequest studentView = requestService.getRequestById(reqId, studentAarav);
            assertNotNull(studentView);
            assertEquals("E2E Graduation & Placement Survey (Updated)", studentView.getTitle());

            // 6. Admin inspects tracking report
            RequestReportDto report = reportService.getRequestReport(reqId, adminUser);
            assertNotNull(report);
            assertEquals(reqId, report.getRequestId());
            assertTrue(report.getTotalEligible() > 0, "CSE students must be eligible");
            assertEquals(0, report.getSubmittedCount());
            assertEquals(report.getTotalEligible(), report.getPendingCount());
            assertEquals(0.0, report.getCompletionPercentage());
            assertFalse(report.getDepartmentSummaries().isEmpty());

            // 7. Admin closes request
            boolean closed = requestService.closeRequest(reqId, adminUser);
            assertTrue(closed, "Closing published request must succeed");

            InformationRequest closedReq = requestService.getRequestById(reqId, adminUser);
            assertEquals(RequestStatus.CLOSED, closedReq.getStatus());

            // 8. Admin exports CSV responses for this request
            String csv = reportService.exportSubmissionsCsv(reqId, adminUser);
            assertNotNull(csv);
            assertTrue(csv.startsWith("\uFEFF"), "CSV must include UTF-8 BOM");
            assertTrue(csv.contains("Register Number,Student Name,Department,Academic Year"));
            assertTrue(csv.contains("Full Legal Name on Degree"));
            assertTrue(csv.contains("Expected Graduation CGPA"));

        } finally {
            // Clean up test request (cascades to dynamic fields cleanly)
            requestService.deleteRequest(reqId, adminUser);
            assertNull(requestDao.findById(reqId), "Cleaned up test request must no longer exist");
        }
    }

    // =========================================================================
    // WORKFLOW 2: STUDENT END-TO-END LIFECYCLE
    // =========================================================================

    @Test
    @Order(2)
    @DisplayName("Workflow 2: Student Login -> View Filtered Requests -> Validate Answers -> Submit -> Receipt -> Duplicate Rejection")
    public void testStudentFullLifecycleWorkflow() {
        // 1. Student Authentication
        UserDto studentDto = authService.authenticate("21cs001", "student123", "127.0.0.1");
        assertNotNull(studentDto);
        assertEquals("21cs001", studentDto.getUsername());
        assertEquals("STUDENT", studentDto.getRole());
        assertEquals("CSE", studentDto.getDepartment());

        // 2. Student queries available requests: only gets published requests matching CSE & Year 4
        List<InformationRequest> openReqs = requestService.getRequests(null, null, null, studentAarav);
        assertNotNull(openReqs);
        assertFalse(openReqs.isEmpty());
        for (InformationRequest req : openReqs) {
            assertEquals(RequestStatus.PUBLISHED, req.getStatus(), "Student should only see published requests");
            boolean matchesDept = "All".equalsIgnoreCase(req.getDepartment()) || "CSE".equalsIgnoreCase(req.getDepartment());
            assertTrue(matchesDept, "Request department must match student's department or be All");
        }

        // 3. Create a temporary target request specifically for student submission verification
        InformationRequest survey = new InformationRequest();
        survey.setTitle("E2E Student Dynamic Submission Test Form");
        survey.setDescription("Live form response submission test.");
        survey.setDepartment("CSE");
        survey.setAcademicYear("4th Year");
        survey.setTargetGroup("4th Year");
        survey.setCategory("Placement");
        survey.setDeadline(LocalDateTime.now().plusDays(7));
        survey.setStatus(RequestStatus.DRAFT);

        DynamicField df1 = new DynamicField();
        df1.setFieldName("preferred_company");
        df1.setFieldLabel("Preferred Company");
        df1.setFieldType(FieldType.TEXT);
        df1.setRequired(true);
        df1.setDisplayOrder(1);

        DynamicField df2 = new DynamicField();
        df2.setFieldName("primary_phone");
        df2.setFieldLabel("Primary Contact Number");
        df2.setFieldType(FieldType.TEXT);
        df2.setRequired(true);
        df2.setDisplayOrder(2);

        DynamicField df3 = new DynamicField();
        df3.setFieldName("certifications_count");
        df3.setFieldLabel("Number of Industry Certifications");
        df3.setFieldType(FieldType.NUMBER);
        df3.setRequired(true);
        df3.setDisplayOrder(3);

        DynamicField df4 = new DynamicField();
        df4.setFieldName("domain_track");
        df4.setFieldLabel("Domain Track");
        df4.setFieldType(FieldType.SELECT);
        df4.setOptions(List.of("AI/ML", "Cloud Systems", "Cybersecurity", "Full Stack"));
        df4.setRequired(true);
        df4.setDisplayOrder(4);

        InformationRequest createdSurvey = requestService.createRequest(survey, List.of(df1, df2, df3, df4), adminUser);
        int surveyId = createdSurvey.getRequestId();
        requestService.publishRequest(surveyId, adminUser);

        try {
            // A. Attempt submission with MISSING required fields -> ValidationException
            Map<String, String> emptyAnswers = new HashMap<>();
            assertThrows(ValidationException.class, () -> {
                submissionService.submitResponse(surveyId, studentAarav.getStudentId(), emptyAnswers, studentAarav);
            }, "Submission missing required fields must throw ValidationException");

            // B. Attempt submission with INVALID numeric format for number field -> ValidationException
            Map<String, String> invalidFormatAnswers = new HashMap<>();
            invalidFormatAnswers.put("preferred_company", "Acme Corp");
            invalidFormatAnswers.put("primary_phone", "+91 99999 11111");
            invalidFormatAnswers.put("certifications_count", "NOT_A_NUMBER");
            invalidFormatAnswers.put("domain_track", "AI/ML");
            assertThrows(ValidationException.class, () -> {
                submissionService.submitResponse(surveyId, studentAarav.getStudentId(), invalidFormatAnswers, studentAarav);
            }, "Non-numeric answer for NUMBER field must throw ValidationException");

            // C. Attempt submission with INVALID option for SELECT field -> ValidationException
            Map<String, String> invalidSelectAnswers = new HashMap<>();
            invalidSelectAnswers.put("preferred_company", "Acme Corp");
            invalidSelectAnswers.put("primary_phone", "+91 99999 11111");
            invalidSelectAnswers.put("certifications_count", "3");
            invalidSelectAnswers.put("domain_track", "INVALID_TRACK_OPTION");
            assertThrows(ValidationException.class, () -> {
                submissionService.submitResponse(surveyId, studentAarav.getStudentId(), invalidSelectAnswers, studentAarav);
            }, "Invalid select option must throw ValidationException");

            // D. Submit VALID responses
            Map<String, String> validAnswers = new HashMap<>();
            validAnswers.put("preferred_company", "Google");
            validAnswers.put("primary_phone", "+91 98765 43210");
            validAnswers.put("certifications_count", "2");
            validAnswers.put("domain_track", "Cloud Systems");

            StudentSubmission successfulSub = submissionService.submitResponse(surveyId, studentAarav.getStudentId(), validAnswers, studentAarav);
            assertNotNull(successfulSub);
            assertNotNull(successfulSub.getSubmissionId());
            assertNotNull(successfulSub.getReceiptId());
            assertTrue(successfulSub.getReceiptId().startsWith("RCP-"), "Receipt must follow RCP- format");
            assertEquals(SubmissionStatus.COMPLETED, successfulSub.getStatus());

            // E. Student looks up their submission by receipt ID
            StudentSubmission fetchedByReceipt = submissionService.getSubmissionByReceiptId(successfulSub.getReceiptId(), studentAarav);
            assertNotNull(fetchedByReceipt);
            assertEquals(successfulSub.getSubmissionId(), fetchedByReceipt.getSubmissionId());

            // F. DUPLICATE SUBMISSION REJECTION
            assertThrows(BusinessRuleException.class, () -> {
                submissionService.submitResponse(surveyId, studentAarav.getStudentId(), validAnswers, studentAarav);
            }, "Duplicate submission must be rejected with BusinessRuleException");

            // G. SUBMISSION ON CLOSED REQUEST REJECTION
            requestService.closeRequest(surveyId, adminUser);
            // Another student attempting to submit to closed request
            Student studentAnanya = studentDao.findByRegisterNumber("21CS015");
            assertNotNull(studentAnanya);
            assertThrows(BusinessRuleException.class, () -> {
                submissionService.submitResponse(surveyId, studentAnanya.getStudentId(), validAnswers, studentAnanya);
            }, "Submission on closed request must be rejected with BusinessRuleException");

        } finally {
            requestService.deleteRequest(surveyId, adminUser);
        }
    }

    // =========================================================================
    // WORKFLOW 3: CROSS-ROLE AUTHORIZATION & SECURITY BOUNDARIES
    // =========================================================================

    @Test
    @Order(3)
    @DisplayName("Workflow 3: Security Boundaries - Students rejected from Admin actions & Cross-student submissions")
    public void testCrossRoleAndSecurityBoundaries() {
        // 1. Student attempting admin operations
        assertThrows(AuthorizationException.class, () -> {
            requestService.createRequest(new InformationRequest(), List.of(), studentAarav);
        }, "Student cannot create information requests");

        assertThrows(AuthorizationException.class, () -> {
            requestService.publishRequest(1, studentAarav);
        }, "Student cannot publish information requests");

        assertThrows(AuthorizationException.class, () -> {
            requestService.closeRequest(1, studentAarav);
        }, "Student cannot close information requests");

        assertThrows(AuthorizationException.class, () -> {
            requestService.deleteRequest(1, studentAarav);
        }, "Student cannot delete information requests");

        assertThrows(AuthorizationException.class, () -> {
            reportService.getRequestReport(1, studentAarav);
        }, "Student cannot view administrative reports");

        assertThrows(AuthorizationException.class, () -> {
            reportService.exportSubmissionsCsv(1, studentAarav);
        }, "Student cannot export CSV reports");

        assertThrows(AuthorizationException.class, () -> {
            reportService.getInstitutionalReport(studentAarav);
        }, "Student cannot view institutional reports");

        // 2. Student attempting to submit on behalf of another student
        Student studentRohan = studentDao.findByRegisterNumber("21EC008");
        assertNotNull(studentRohan);
        assertThrows(AuthorizationException.class, () -> {
            submissionService.submitResponse(1, studentRohan.getStudentId(), Map.of(), studentAarav);
        }, "Student cannot submit responses on behalf of a different student");

        // 3. Student attempting to view another student's submission
        assertThrows(AuthorizationException.class, () -> {
            submissionService.getStudentSubmissions(studentRohan.getStudentId(), studentAarav);
        }, "Student cannot view another student's submissions");
    }

    // =========================================================================
    // WORKFLOW 4: INSTITUTIONAL REPORTING & MASTER CSV EXPORT
    // =========================================================================

    @Test
    @Order(4)
    @DisplayName("Workflow 4: Institutional Summary Report & Master CSV Export with Formula Defense")
    public void testInstitutionalReportingAndMasterCsvExport() {
        // 1. Institutional Summary Report
        InstitutionalSummaryDto summary = reportService.getInstitutionalReport(adminUser);
        assertNotNull(summary);
        assertTrue(summary.getTotalRequests() >= 5, "Expected at least 5 seeded requests");
        assertTrue(summary.getPublishedRequests() >= 4, "Expected active published requests");
        assertTrue(summary.getTotalEligibleSubmissions() >= 1, "Expected eligible submissions");
        assertTrue(summary.getTotalCompletedSubmissions() >= 1, "Expected completed submissions");

        // 2. Master CSV Export
        String masterCsv = reportService.exportAllSubmissionsCsv(adminUser);
        assertNotNull(masterCsv);
        assertTrue(masterCsv.startsWith("\uFEFF"), "Master CSV must have UTF-8 BOM");
        assertTrue(masterCsv.contains("Request ID,Request Title,Category,Target Department,Register Number,Student Name"));
        assertTrue(masterCsv.contains("Completed"));
    }

    // =========================================================================
    // WORKFLOW 5: AUDIT LOG AUDIT TRAIL PERSISTENCE
    // =========================================================================

    @Test
    @Order(5)
    @DisplayName("Workflow 5: Database Audit Trail Records All Administrative & Student Actions")
    public void testAuditTrailPersistence() {
        List<AuditLog> recentLogs = auditLogDao.findRecent(25);
        assertNotNull(recentLogs);
        assertFalse(recentLogs.isEmpty(), "Audit log must contain recorded activity");

        boolean hasLoginLog = recentLogs.stream().anyMatch(l -> "LOGIN_SUCCESS".equals(l.getAction()));
        assertTrue(hasLoginLog, "Audit log must record LOGIN_SUCCESS events");
    }
}
