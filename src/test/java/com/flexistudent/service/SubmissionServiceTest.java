package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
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
import com.flexistudent.model.enums.FieldType;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.model.enums.SubmissionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SubmissionServiceTest {

    @Mock
    private StudentSubmissionDao submissionDao;

    @Mock
    private InformationRequestDao requestDao;

    @Mock
    private StudentDao studentDao;

    @Mock
    private AuditLogDao auditLogDao;

    private SubmissionService submissionService;

    private Admin adminUser;
    private Student student1;
    private Student student2;
    private InformationRequest publishedRequest;

    @BeforeEach
    public void setup() {
        submissionService = new SubmissionService(submissionDao, requestDao, studentDao, auditLogDao);

        adminUser = new Admin(1, "admin", "hash", "admin@college.edu");

        student1 = new Student(2, "21cs001", "hash", "aarav@college.edu", "21CS001", "Aarav", "CSE", 4);
        student1.setStudentId(10);

        student2 = new Student(3, "21cs015", "hash", "ananya@college.edu", "21CS015", "Ananya", "CSE", 4);
        student2.setStudentId(20);

        publishedRequest = new InformationRequest();
        publishedRequest.setRequestId(100);
        publishedRequest.setTitle("Hostel Allotment");
        publishedRequest.setStatus(RequestStatus.PUBLISHED);
        publishedRequest.setDeadline(LocalDateTime.now().plusDays(5));

        DynamicField f1 = new DynamicField(1, 100, "room_type", "Room Type", FieldType.SELECT, true, 1);
        f1.setOptions(List.of("Single AC", "Double Non-AC"));

        DynamicField f2 = new DynamicField(2, 100, "emergency_contact", "Emergency Contact", FieldType.TEXT, true, 2);

        publishedRequest.addField(f1);
        publishedRequest.addField(f2);
    }

    @Test
    @DisplayName("Successful submission saves answers atomically and generates receipt")
    public void testSubmitResponseSuccess() {
        when(studentDao.findById(10)).thenReturn(student1);
        when(requestDao.findByIdWithFields(100)).thenReturn(publishedRequest);
        when(submissionDao.findByRequestAndStudent(100, 10)).thenReturn(null);
        when(submissionDao.submitWithAnswers(any(), any())).thenAnswer(invocation -> {
            StudentSubmission s = invocation.getArgument(0);
            s.setSubmissionId(501);
            return true;
        });

        Map<String, String> answers = Map.of(
                "room_type", "Single AC",
                "emergency_contact", "+91 98765 00000"
        );

        StudentSubmission result = submissionService.submitResponse(100, 10, answers, student1);

        assertNotNull(result);
        assertTrue(result.isCompleted());
        assertNotNull(result.getReceiptId());
        assertTrue(result.getReceiptId().startsWith("RCP-"));
        verify(submissionDao).submitWithAnswers(any(), any());
    }

    @Test
    @DisplayName("Student CANNOT submit for another student (throws AuthorizationException)")
    public void testStudentCannotSubmitForOtherStudent() {
        when(studentDao.findById(20)).thenReturn(student2);

        // Student 1 tries to submit with studentId=20 (Student 2)
        assertThrows(AuthorizationException.class, () ->
                submissionService.submitResponse(100, 20, Map.of(), student1));
    }

    @Test
    @DisplayName("Submission fails if request is expired (throws BusinessRuleException)")
    public void testSubmitExpiredRequest() {
        publishedRequest.setDeadline(LocalDateTime.now().minusDays(1)); // Expired

        when(studentDao.findById(10)).thenReturn(student1);
        when(requestDao.findByIdWithFields(100)).thenReturn(publishedRequest);

        assertThrows(BusinessRuleException.class, () ->
                submissionService.submitResponse(100, 10, Map.of("room_type", "Single AC"), student1));
    }

    @Test
    @DisplayName("Submission fails if request is CLOSED or DRAFT (throws BusinessRuleException)")
    public void testSubmitClosedRequest() {
        publishedRequest.setStatus(RequestStatus.CLOSED);

        when(studentDao.findById(10)).thenReturn(student1);
        when(requestDao.findByIdWithFields(100)).thenReturn(publishedRequest);

        assertThrows(BusinessRuleException.class, () ->
                submissionService.submitResponse(100, 10, Map.of(), student1));
    }

    @Test
    @DisplayName("Duplicate completed submission is rejected (throws BusinessRuleException)")
    public void testDuplicateSubmissionRejected() {
        StudentSubmission existing = new StudentSubmission(500, 100, 10);
        existing.setStatus(SubmissionStatus.COMPLETED);
        existing.setReceiptId("RCP-EXISTING-1234");

        when(studentDao.findById(10)).thenReturn(student1);
        when(requestDao.findByIdWithFields(100)).thenReturn(publishedRequest);
        when(submissionDao.findByRequestAndStudent(100, 10)).thenReturn(existing);

        assertThrows(BusinessRuleException.class, () ->
                submissionService.submitResponse(100, 10, Map.of(), student1));
    }

    @Test
    @DisplayName("Validation fails when required fields are missing or select value invalid")
    public void testAnswerValidationFailures() {
        when(studentDao.findById(10)).thenReturn(student1);
        when(requestDao.findByIdWithFields(100)).thenReturn(publishedRequest);

        // Missing emergency_contact & invalid room_type option
        Map<String, String> invalidAnswers = Map.of(
                "room_type", "Penthouse Suite" // not in options
        );

        assertThrows(ValidationException.class, () ->
                submissionService.submitResponse(100, 10, invalidAnswers, student1));
    }

    @Test
    @DisplayName("Admin can verify completed submission, cannot verify incomplete submission")
    public void testVerifySubmission() {
        StudentSubmission completed = new StudentSubmission(601, 100, 10);
        completed.setStatus(SubmissionStatus.COMPLETED);

        when(submissionDao.findById(601)).thenReturn(completed);
        when(submissionDao.verifySubmission(601, 1)).thenReturn(true);

        boolean verified = submissionService.verifySubmission(601, adminUser);
        assertTrue(verified);

        StudentSubmission pending = new StudentSubmission(602, 100, 10);
        pending.setStatus(SubmissionStatus.PENDING);
        when(submissionDao.findById(602)).thenReturn(pending);

        assertThrows(BusinessRuleException.class, () ->
                submissionService.verifySubmission(602, adminUser));
    }
}
