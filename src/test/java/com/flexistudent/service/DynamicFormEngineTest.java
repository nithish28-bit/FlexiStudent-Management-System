package com.flexistudent.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.DynamicFieldDao;
import com.flexistudent.dao.InformationRequestDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.dao.StudentSubmissionDao;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.BusinessRuleException;
import com.flexistudent.exception.ValidationException;
import com.flexistudent.model.Admin;
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.SubmissionAnswer;
import com.flexistudent.model.enums.FieldType;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.util.JsonUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Comprehensive test suite verifying the Dynamic Form Engine & Validation (Stage 6):
 * 1. All supported field types (TEXT, TEXTAREA, NUMBER, EMAIL, DATE, URL, SELECT).
 * 2. Required vs optional field rules and empty value handling.
 * 3. Select options restriction and fallback parsing.
 * 4. Unknown and mismatched field IDs detection.
 * 5. Draft creation, draft editing, publishing, and closing lifecycle states.
 * 6. Submission deadline enforcement and duplicate completion prevention.
 * 7. Role-based security and student department/year targeting enforcement.
 * 8. JSON contract serialization, deserialization, and frontend FormField aliases.
 */
@ExtendWith(MockitoExtension.class)
public class DynamicFormEngineTest {

    @Mock
    private InformationRequestDao requestDao;

    @Mock
    private DynamicFieldDao fieldDao;

    @Mock
    private AuditLogDao auditLogDao;

    @Mock
    private StudentDao studentDao;

    @Mock
    private StudentSubmissionDao submissionDao;

    private InformationRequestService requestService;
    private SubmissionService submissionService;

    private Admin adminUser;
    private Student cseStudent;
    private Student mechStudent;

    @BeforeEach
    public void setup() {
        requestService = new InformationRequestService(requestDao, fieldDao, auditLogDao, studentDao);
        submissionService = new SubmissionService(submissionDao, requestDao, studentDao, auditLogDao);

        adminUser = new Admin(1, "admin", "hash", "admin@college.edu");
        cseStudent = new Student(2, "21cs001", "hash", "aarav@college.edu", "21CS001", "Aarav", "CSE", 4);
        cseStudent.setStudentId(101);

        mechStudent = new Student(3, "21me005", "hash", "rohan@college.edu", "21ME005", "Rohan", "Mechanical", 2);
        mechStudent.setStudentId(102);
    }

    // =========================================================================
    // 1. FIELD TYPE VALIDATION (TEXT, TEXTAREA, NUMBER, EMAIL, DATE, URL, SELECT)
    // =========================================================================

    @Test
    @DisplayName("FieldType: TEXT & TEXTAREA validate strings, non-emptiness, and bounds")
    public void testTextAndTextareaValidation() {
        DynamicField textField = new DynamicField(1, 10, "full_name", "Full Name", FieldType.TEXT, true, 1);
        DynamicField textAreaField = new DynamicField(2, 10, "address", "Permanent Address", FieldType.TEXTAREA, false, 2);

        // Required text
        assertNull(textField.validateValue("Aarav Sharma"));
        assertNotNull(textField.validateValue(""));
        assertNotNull(textField.validateValue("   "));
        assertNotNull(textField.validateValue(null));

        // Optional textarea
        assertNull(textAreaField.validateValue(""));
        assertNull(textAreaField.validateValue(null));
        assertNull(textAreaField.validateValue("Flat 402, Green Avenue, Bangalore"));
    }

    @Test
    @DisplayName("FieldType: NUMBER validates integers, decimals, and rejects non-numeric input")
    public void testNumberValidation() {
        DynamicField numField = new DynamicField(3, 10, "cgpa", "CGPA Score", FieldType.NUMBER, true, 1);

        assertNull(numField.validateValue("8.75"));
        assertNull(numField.validateValue("10"));
        assertNull(numField.validateValue("0.0"));

        String error = numField.validateValue("eight-point-five");
        assertNotNull(error);
        assertTrue(error.contains("must be a valid number"));

        assertNotNull(numField.validateValue("8.75.2"));
        assertNotNull(numField.validateValue("N/A"));
    }

    @Test
    @DisplayName("FieldType: EMAIL validates RFC email syntax and rejects invalid formats")
    public void testEmailValidation() {
        DynamicField emailField = new DynamicField(4, 10, "alt_email", "Alternate Email", FieldType.EMAIL, true, 1);

        assertNull(emailField.validateValue("aarav.sharma@college.edu"));
        assertNull(emailField.validateValue("student123@domain.co.in"));

        String err1 = emailField.validateValue("not-an-email");
        assertNotNull(err1);
        assertTrue(err1.contains("must be a valid email address"));

        assertNotNull(emailField.validateValue("student@"));
        assertNotNull(emailField.validateValue("@domain.com"));
        assertNotNull(emailField.validateValue("student@domain"));
    }

    @Test
    @DisplayName("FieldType: DATE validates standard ISO YYYY-MM-DD dates and rejects malformed dates")
    public void testDateValidation() {
        DynamicField dateField = new DynamicField(5, 10, "dob", "Date of Birth", FieldType.DATE, true, 1);

        assertNull(dateField.validateValue("2004-05-15"));
        assertNull(dateField.validateValue("2026-12-31"));

        String err = dateField.validateValue("15-05-2004");
        assertNotNull(err);
        assertTrue(err.contains("YYYY-MM-DD"));

        assertNotNull(dateField.validateValue("2024/05/15"));
        assertNotNull(dateField.validateValue("Yesterday"));
    }

    @Test
    @DisplayName("FieldType: URL validates HTTP/HTTPS protocols and rejects plain text")
    public void testUrlValidation() {
        DynamicField urlField = new DynamicField(6, 10, "github_url", "GitHub Profile", FieldType.URL, true, 1);

        assertNull(urlField.validateValue("https://github.com/aarav"));
        assertNull(urlField.validateValue("http://portfolio.dev"));

        String err = urlField.validateValue("aarav-profile-link");
        assertNotNull(err);
        assertTrue(err.contains("must be a valid URL"));

        assertNotNull(urlField.validateValue("ftp://fileserver.com"));
    }

    @Test
    @DisplayName("FieldType: SELECT enforces allowed options and parses JSON or comma-separated lists")
    public void testSelectValidation() {
        DynamicField selectField = new DynamicField(7, 10, "domain", "Domain Preference", FieldType.SELECT, true, 1);
        selectField.setOptions(List.of("AI & ML", "Web Dev", "Cloud"));

        assertNull(selectField.validateValue("AI & ML"));
        assertNull(selectField.validateValue("Web Dev"));

        String err = selectField.validateValue("Quantum Computing");
        assertNotNull(err);
        assertTrue(err.contains("must be one of: [AI & ML, Web Dev, Cloud]"));

        // Test fallback comma-separated string parsing
        selectField.setOptionsJson("Option 1, Option 2, Option 3");
        assertEquals(3, selectField.getOptions().size());
        assertEquals("Option 1", selectField.getOptions().get(0));
        assertNull(selectField.validateValue("Option 2"));
    }

    // =========================================================================
    // 2. UNKNOWN OR MISMATCHED FIELD IDS DETECTION
    // =========================================================================

    @Test
    @DisplayName("Submission rejects unknown or foreign field IDs not belonging to the request")
    public void testRejectsUnknownOrMismatchedFieldIds() {
        InformationRequest req = new InformationRequest();
        req.setRequestId(200);
        req.setTitle("Graduation Survey");
        req.setStatus(RequestStatus.PUBLISHED);
        req.setDeadline(LocalDateTime.now().plusDays(5));
        req.setDepartment("All");

        DynamicField f1 = new DynamicField(10, 200, "fav_subject", "Favorite Subject", FieldType.TEXT, true, 1);
        req.addField(f1);

        when(studentDao.findById(101)).thenReturn(cseStudent);
        when(requestDao.findByIdWithFields(200)).thenReturn(req);
        when(submissionDao.findByRequestAndStudent(200, 101)).thenReturn(null);

        // Submitting an answer dictionary that includes a rogue field from another request
        Map<String, String> answersWithRogueField = new HashMap<>();
        answersWithRogueField.put("fav_subject", "Operating Systems");
        answersWithRogueField.put("foreign_field_from_other_form", "Malicious Payload");

        ValidationException ex = assertThrows(ValidationException.class, () ->
                submissionService.submitResponse(200, 101, answersWithRogueField, cseStudent));

        assertTrue(ex.getMessage().contains("foreign_field_from_other_form"));
        assertTrue(ex.getMessage().contains("does not belong to this information request"));
    }

    // =========================================================================
    // 3. FORM LIFECYCLE: DRAFT, EDIT DRAFT, PUBLISH, CLOSE
    // =========================================================================

    @Test
    @DisplayName("Admin can create a draft form and subsequently update/edit its dynamic fields")
    public void testDraftCreationAndEditing() {
        InformationRequest draft = new InformationRequest();
        draft.setTitle("Tech Symposium Form");
        draft.setDeadline(LocalDateTime.now().plusDays(10));
        draft.setStatus(RequestStatus.DRAFT);

        DynamicField f1 = new DynamicField(null, null, "track", "Track", FieldType.TEXT, true, 1);
        List<DynamicField> initialFields = List.of(f1);

        when(requestDao.createWithFields(any())).thenReturn(true);
        InformationRequest created = requestService.createRequest(draft, initialFields, adminUser);
        assertNotNull(created);
        assertEquals(RequestStatus.DRAFT, created.getStatus());

        // Now edit the draft: add a second field and change title
        InformationRequest updatedHeader = new InformationRequest();
        updatedHeader.setRequestId(50);
        updatedHeader.setTitle("Tech Symposium Form 2026 (Updated)");
        updatedHeader.setDeadline(LocalDateTime.now().plusDays(12));

        DynamicField f2 = new DynamicField(null, 50, "dietary", "Dietary Needs", FieldType.TEXT, false, 2);
        List<DynamicField> updatedFields = List.of(f1, f2);

        when(requestDao.findByIdWithFields(50)).thenReturn(draft);
        when(requestDao.updateWithFields(any(), any())).thenReturn(true);

        InformationRequest result = requestService.updateRequest(50, updatedHeader, updatedFields, adminUser);
        assertNotNull(result);
        assertEquals(2, result.getFields().size());
        verify(requestDao).updateWithFields(any(), eq(updatedFields));
    }

    @Test
    @DisplayName("Editing forms is rejected if form is already PUBLISHED or CLOSED")
    public void testCannotEditPublishedOrClosedForm() {
        InformationRequest publishedReq = new InformationRequest();
        publishedReq.setRequestId(60);
        publishedReq.setStatus(RequestStatus.PUBLISHED);

        when(requestDao.findByIdWithFields(60)).thenReturn(publishedReq);

        InformationRequest editAttempt = new InformationRequest();
        editAttempt.setTitle("Attempted edit");
        editAttempt.setDeadline(LocalDateTime.now().plusDays(5));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                requestService.updateRequest(60, editAttempt, List.of(new DynamicField(null, 60, "f", "l", FieldType.TEXT, true, 1)), adminUser));

        assertTrue(ex.getMessage().contains("Only DRAFT requests can be modified"));
    }

    @Test
    @DisplayName("Submissions are rejected on DRAFT or CLOSED forms")
    public void testSubmissionRejectedOnDraftOrClosedForm() {
        InformationRequest draftReq = new InformationRequest();
        draftReq.setRequestId(70);
        draftReq.setStatus(RequestStatus.DRAFT);

        when(studentDao.findById(101)).thenReturn(cseStudent);
        when(requestDao.findByIdWithFields(70)).thenReturn(draftReq);

        Map<String, String> answers = Map.of("any", "val");

        BusinessRuleException ex1 = assertThrows(BusinessRuleException.class, () ->
                submissionService.submitResponse(70, 101, answers, cseStudent));
        assertTrue(ex1.getMessage().toLowerCase().contains("draft"));

        // Test CLOSED
        InformationRequest closedReq = new InformationRequest();
        closedReq.setRequestId(71);
        closedReq.setStatus(RequestStatus.CLOSED);

        when(requestDao.findByIdWithFields(71)).thenReturn(closedReq);

        BusinessRuleException ex2 = assertThrows(BusinessRuleException.class, () ->
                submissionService.submitResponse(71, 101, answers, cseStudent));
        assertTrue(ex2.getMessage().toLowerCase().contains("closed"));
    }

    // =========================================================================
    // 4. DEADLINE ENFORCEMENT & DUPLICATE SUBMISSIONS
    // =========================================================================

    @Test
    @DisplayName("Submissions are rejected when deadline has expired")
    public void testSubmissionPastDeadlineRejected() {
        InformationRequest expiredReq = new InformationRequest();
        expiredReq.setRequestId(80);
        expiredReq.setStatus(RequestStatus.PUBLISHED);
        expiredReq.setDeadline(LocalDateTime.now().minusDays(1)); // Expired yesterday

        when(studentDao.findById(101)).thenReturn(cseStudent);
        when(requestDao.findByIdWithFields(80)).thenReturn(expiredReq);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                submissionService.submitResponse(80, 101, Map.of(), cseStudent));

        assertTrue(ex.getMessage().contains("deadline has passed"));
    }

    @Test
    @DisplayName("Duplicate completed submission is prevented and cites existing receipt")
    public void testDuplicateSubmissionPrevented() {
        InformationRequest activeReq = new InformationRequest();
        activeReq.setRequestId(90);
        activeReq.setStatus(RequestStatus.PUBLISHED);
        activeReq.setDeadline(LocalDateTime.now().plusDays(5));
        activeReq.setDepartment("All");

        StudentSubmission priorSubmission = new StudentSubmission();
        priorSubmission.markCompleted();
        priorSubmission.setReceiptId("RCP-20261013-DEMO");

        when(studentDao.findById(101)).thenReturn(cseStudent);
        when(requestDao.findByIdWithFields(90)).thenReturn(activeReq);
        when(submissionDao.findByRequestAndStudent(90, 101)).thenReturn(priorSubmission);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                submissionService.submitResponse(90, 101, Map.of(), cseStudent));

        assertTrue(ex.getMessage().contains("already submitted"));
        assertTrue(ex.getMessage().contains("RCP-20261013-DEMO"));
    }

    // =========================================================================
    // 5. ROLE-BASED ACCESS & STUDENT TARGETING
    // =========================================================================

    @Test
    @DisplayName("Non-admin users cannot create, edit, publish, close, or delete requests")
    public void testNonAdminCannotManageForms() {
        InformationRequest req = new InformationRequest();
        req.setTitle("Test");
        req.setDeadline(LocalDateTime.now().plusDays(5));

        assertThrows(AuthorizationException.class, () ->
                requestService.createRequest(req, List.of(), cseStudent));

        assertThrows(AuthorizationException.class, () ->
                requestService.updateRequest(1, req, List.of(), cseStudent));

        assertThrows(AuthorizationException.class, () ->
                requestService.publishRequest(1, cseStudent));

        assertThrows(AuthorizationException.class, () ->
                requestService.closeRequest(1, cseStudent));

        assertThrows(AuthorizationException.class, () ->
                requestService.deleteRequest(1, cseStudent));
    }

    @Test
    @DisplayName("Student is rejected when viewing or submitting a form targeted to another department")
    public void testStudentDepartmentTargetingEnforced() {
        InformationRequest cseOnlyReq = new InformationRequest();
        cseOnlyReq.setRequestId(100);
        cseOnlyReq.setStatus(RequestStatus.PUBLISHED);
        cseOnlyReq.setDeadline(LocalDateTime.now().plusDays(5));
        cseOnlyReq.setDepartment("CSE");
        cseOnlyReq.setAcademicYear("All");

        // Mechanical student trying to view CSE request
        when(requestDao.findByIdWithFields(100)).thenReturn(cseOnlyReq);

        assertThrows(AuthorizationException.class, () ->
                requestService.getRequestById(100, mechStudent));

        // Mechanical student trying to submit to CSE request
        when(studentDao.findById(102)).thenReturn(mechStudent);

        assertThrows(AuthorizationException.class, () ->
                submissionService.submitResponse(100, 102, Map.of(), mechStudent));
    }

    // =========================================================================
    // 6. JSON SERIALIZATION & FRONTEND COMPATIBILITY
    // =========================================================================

    @Test
    @DisplayName("DynamicField serializes and deserializes with frontend FormField property names")
    public void testDynamicFieldJsonCompatibility() {
        DynamicField field = new DynamicField(99, 10, "linkedin_profile", "LinkedIn URL", FieldType.URL, true, 3);
        field.setPlaceholder("https://linkedin.com/in/...");
        field.setHelpText("Provide verified public profile");

        String json = JsonUtil.toJson(field);
        assertTrue(json.contains("\"id\":99"));
        assertTrue(json.contains("\"fieldId\":99"));
        assertTrue(json.contains("\"name\":\"linkedin_profile\""));
        assertTrue(json.contains("\"fieldName\":\"linkedin_profile\""));
        assertTrue(json.contains("\"label\":\"LinkedIn URL\""));
        assertTrue(json.contains("\"type\":\"url\""));
        assertTrue(json.contains("\"required\":true"));

        // Deserializing frontend-shaped JSON object
        String frontendJson = """
            {
                "id": 105,
                "name": "cgpa_score",
                "label": "Cumulative GPA",
                "type": "number",
                "placeholder": "e.g. 9.1",
                "required": true,
                "options": []
            }
            """;
        DynamicField parsed = JsonUtil.fromJson(frontendJson, DynamicField.class);
        assertNotNull(parsed);
        assertEquals(105, parsed.getFieldId());
        assertEquals("cgpa_score", parsed.getFieldName());
        assertEquals("Cumulative GPA", parsed.getFieldLabel());
        assertEquals(FieldType.NUMBER, parsed.getFieldType());
        assertTrue(parsed.isRequired());
    }

    @Test
    @DisplayName("StudentSubmission JSON output includes answersMap matching Record<string, string>")
    public void testStudentSubmissionAnswersMapJson() {
        StudentSubmission sub = new StudentSubmission(500, 20, 101);
        sub.markCompleted();

        SubmissionAnswer a1 = new SubmissionAnswer(1, 10, "8.90");
        a1.setFieldName("cgpa");

        SubmissionAnswer a2 = new SubmissionAnswer(2, 11, "Single AC");
        a2.setFieldName("room_choice");

        sub.addAnswer(a1);
        sub.addAnswer(a2);

        String json = JsonUtil.toJson(sub);
        assertTrue(json.contains("\"answersMap\""));
        assertTrue(json.contains("\"cgpa\":\"8.90\""));
        assertTrue(json.contains("\"room_choice\":\"Single AC\""));
    }
}
