package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.InformationRequestDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.dao.StudentSubmissionDao;
import com.flexistudent.dto.DepartmentSummaryDto;
import com.flexistudent.dto.InstitutionalSummaryDto;
import com.flexistudent.dto.RequestReportDto;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.ResourceNotFoundException;
import com.flexistudent.model.Admin;
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.SubmissionAnswer;
import com.flexistudent.model.enums.FieldType;
import com.flexistudent.model.enums.RequestStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests verifying ReportService calculations, department-level summaries,
 * CSV generation, and security boundaries (Stage 7).
 */
@ExtendWith(MockitoExtension.class)
public class ReportServiceTest {

    @Mock
    private InformationRequestDao requestDao;

    @Mock
    private StudentDao studentDao;

    @Mock
    private StudentSubmissionDao submissionDao;

    @Mock
    private AuditLogDao auditLogDao;

    private ReportService reportService;

    private Admin adminUser;
    private Student studentUser;
    private InformationRequest testRequest;
    private List<Student> students;

    @BeforeEach
    public void setup() {
        reportService = new ReportService(requestDao, studentDao, submissionDao, auditLogDao);

        adminUser = new Admin(1, "admin", "hash", "admin@college.edu");
        studentUser = new Student(2, "21cs001", "hash", "aarav@college.edu", "21CS001", "Aarav", "CSE", 4);
        studentUser.setStudentId(10);

        // Test request targeting CSE and 4th Year
        testRequest = new InformationRequest();
        testRequest.setRequestId(100);
        testRequest.setTitle("Final Year Placement Preferences");
        testRequest.setCategory("Placement");
        testRequest.setDepartment("CSE");
        testRequest.setAcademicYear("4th Year");
        testRequest.setStatus(RequestStatus.PUBLISHED);
        testRequest.setDeadline(LocalDateTime.now().plusDays(10));

        DynamicField f1 = new DynamicField(1, 100, "cgpa", "Current CGPA", FieldType.NUMBER, true, 1);
        DynamicField f2 = new DynamicField(2, 100, "domain", "Preferred Domain", FieldType.SELECT, true, 2);
        testRequest.addField(f1);
        testRequest.addField(f2);

        // 4 students: 2 eligible in CSE (year 4), 1 in CSE (year 2), 1 in ECE (year 4)
        Student s1 = new Student(2, "21cs001", "hash", "s1@test.edu", "21CS001", "Aarav Sharma", "CSE", 4);
        s1.setStudentId(10);
        s1.setSection("A");

        Student s2 = new Student(3, "21cs002", "hash", "s2@test.edu", "21CS002", "Ananya Rao", "CSE", 4);
        s2.setStudentId(11);
        s2.setSection("B");

        Student s3 = new Student(4, "23cs001", "hash", "s3@test.edu", "23CS001", "Vikram Patel", "CSE", 2); // ineligible year
        s3.setStudentId(12);

        Student s4 = new Student(5, "21ec001", "hash", "s4@test.edu", "21EC001", "Priya Nair", "ECE", 4); // ineligible dept
        s4.setStudentId(13);

        students = List.of(s1, s2, s3, s4);
    }

    @Test
    @DisplayName("Request report accurately calculates eligible, completed, pending counts, and completion percentage")
    public void testGetRequestReportCalculations() {
        // Mock 1 completed submission from student s1
        StudentSubmission sub1 = new StudentSubmission(501, 100, 10);
        sub1.markCompleted();
        sub1.setReceiptId("RCP-20261015-001");
        sub1.setVerified(true);

        when(requestDao.findByIdWithFields(100)).thenReturn(testRequest);
        when(studentDao.findAll()).thenReturn(students);
        when(submissionDao.findByRequestIdWithAnswers(100)).thenReturn(List.of(sub1));

        RequestReportDto report = reportService.getRequestReport(100, adminUser);

        assertNotNull(report);
        assertEquals(100, report.getRequestId());
        assertEquals("Final Year Placement Preferences", report.getTitle());
        assertEquals(2, report.getFieldCount());

        // Eligible students: only s1 and s2 match CSE and 4th Year -> 2 eligible
        assertEquals(2, report.getTotalEligible());
        assertEquals(1, report.getSubmittedCount());
        assertEquals(1, report.getPendingCount()); // 2 - 1 = 1 pending
        assertEquals(1, report.getVerifiedCount());
        assertEquals(50.0, report.getCompletionPercentage()); // 1 / 2 * 100 = 50.0%

        // Department breakdown
        assertEquals(1, report.getDepartmentSummaries().size());
        DepartmentSummaryDto cseSummary = report.getDepartmentSummaries().get(0);
        assertEquals("CSE", cseSummary.getDepartment());
        assertEquals(2, cseSummary.getTotalEligible());
        assertEquals(1, cseSummary.getSubmittedCount());
        assertEquals(1, cseSummary.getPendingCount());
        assertEquals(1, cseSummary.getVerifiedCount());
        assertEquals(50.0, cseSummary.getCompletionPercentage());
    }

    @Test
    @DisplayName("Request report handles zero eligible students gracefully with 0.0% completion")
    public void testGetRequestReportZeroEligible() {
        InformationRequest mechRequest = new InformationRequest();
        mechRequest.setRequestId(200);
        mechRequest.setTitle("Mechanical Workshop Form");
        mechRequest.setDepartment("Mechanical");
        mechRequest.setAcademicYear("1st Year");

        when(requestDao.findByIdWithFields(200)).thenReturn(mechRequest);
        when(studentDao.findAll()).thenReturn(students); // no students match Mechanical 1st Year
        when(submissionDao.findByRequestIdWithAnswers(200)).thenReturn(List.of());

        RequestReportDto report = reportService.getRequestReport(200, adminUser);
        assertNotNull(report);
        assertEquals(0, report.getTotalEligible());
        assertEquals(0, report.getSubmittedCount());
        assertEquals(0, report.getPendingCount());
        assertEquals(0.0, report.getCompletionPercentage());
        assertTrue(report.getDepartmentSummaries().isEmpty());
    }

    @Test
    @DisplayName("Institutional report aggregates all requests and rolls up college-wide compliance")
    public void testInstitutionalReportAggregation() {
        InformationRequest r1 = new InformationRequest();
        r1.setRequestId(100);
        r1.setTitle("Req 1");
        r1.setDepartment("All");
        r1.setAcademicYear("All");
        r1.setStatus(RequestStatus.PUBLISHED);

        InformationRequest r2 = new InformationRequest();
        r2.setRequestId(101);
        r2.setTitle("Req 2");
        r2.setDepartment("All");
        r2.setAcademicYear("All");
        r2.setStatus(RequestStatus.DRAFT);

        when(requestDao.findAllWithFields()).thenReturn(List.of(r1, r2));
        when(studentDao.findAll()).thenReturn(students); // 4 students eligible for "All"

        // r1 has 2 completed submissions
        StudentSubmission sub1 = new StudentSubmission(1, 100, 10);
        sub1.markCompleted();
        StudentSubmission sub2 = new StudentSubmission(2, 100, 11);
        sub2.markCompleted();
        when(submissionDao.findByRequestIdWithAnswers(100)).thenReturn(List.of(sub1, sub2));
        when(submissionDao.findByRequestIdWithAnswers(101)).thenReturn(List.of());

        InstitutionalSummaryDto institutional = reportService.getInstitutionalReport(adminUser);

        assertNotNull(institutional);
        assertEquals(2, institutional.getTotalRequests());
        assertEquals(1, institutional.getPublishedRequests());
        assertEquals(1, institutional.getDraftRequests());
        assertEquals(0, institutional.getClosedRequests());

        // Total eligible: 4 students for r1 + 4 students for r2 = 8 total eligible
        assertEquals(8, institutional.getTotalEligibleSubmissions());
        assertEquals(2, institutional.getTotalCompletedSubmissions());
        assertEquals(6, institutional.getTotalPendingSubmissions());
        assertEquals(25.0, institutional.getOverallCompletionPercentage()); // 2 / 8 * 100 = 25.0%
    }

    @Test
    @DisplayName("CSV export generates valid RFC 4180 document with dynamic field headers and sanitizes formula injection")
    public void testExportSubmissionsCsv() {
        // Submission with dynamic answers and formula injection attempt
        StudentSubmission sub = new StudentSubmission(601, 100, 10);
        sub.markCompleted();
        sub.setReceiptId("RCP-20261015-EXC");
        sub.setSubmittedAt(LocalDateTime.of(2026, 10, 15, 14, 30, 0));
        sub.setVerified(true);

        SubmissionAnswer a1 = new SubmissionAnswer(1, 1, "8.95");
        a1.setFieldName("cgpa");

        // Formula injection attempt in dynamic field answer: "=cmd|' /C calc'!A0"
        SubmissionAnswer a2 = new SubmissionAnswer(2, 2, "=cmd|' /C calc'!A0");
        a2.setFieldName("domain");

        sub.addAnswer(a1);
        sub.addAnswer(a2);

        when(requestDao.findByIdWithFields(100)).thenReturn(testRequest);
        when(studentDao.findAll()).thenReturn(students);
        when(submissionDao.findByRequestIdWithAnswers(100)).thenReturn(List.of(sub));

        String csv = reportService.exportSubmissionsCsv(100, adminUser);

        assertNotNull(csv);
        // UTF-8 BOM
        assertTrue(csv.startsWith("\uFEFF"));

        // Headers contain core columns AND dynamic fields
        assertTrue(csv.contains("Register Number,Student Name,Department,Academic Year,Section,Email,Submission Status,Submitted At,Receipt ID,Verified,Current CGPA,Preferred Domain"));

        // Student 1 (submitted) row
        assertTrue(csv.contains("21CS001,Aarav Sharma,CSE,4th Year,A,s1@test.edu,Completed,2026-10-15 14:30:00,RCP-20261015-EXC,YES,8.95"));

        // Formula injection protection: "=cmd|..." must be sanitized with apostrophe prefix
        assertTrue(csv.contains("'=cmd|' /C calc'!A0"));

        // Student 2 (eligible but pending) row
        assertTrue(csv.contains("21CS002,Ananya Rao,CSE,4th Year,B,s2@test.edu,Pending"));

        verify(auditLogDao).log(eq(1), eq("EXPORT_CSV"), eq("information_requests"), eq(100), any(), any());
    }

    @Test
    @DisplayName("Master CSV export outputs all requests and student submissions")
    public void testExportMasterSubmissionsCsv() {
        InformationRequest r1 = new InformationRequest();
        r1.setRequestId(100);
        r1.setTitle("Master Req 1");
        r1.setCategory("Academic");
        r1.setDepartment("CSE");

        when(requestDao.findAll()).thenReturn(List.of(r1));
        when(studentDao.findAll()).thenReturn(students);

        StudentSubmission sub = new StudentSubmission(701, 100, 10);
        sub.markCompleted();
        sub.setReceiptId("RCP-MASTER-001");
        sub.setSubmittedAt(LocalDateTime.of(2026, 10, 15, 10, 0, 0));

        when(submissionDao.findByRequestId(100)).thenReturn(List.of(sub));

        String csv = reportService.exportAllSubmissionsCsv(adminUser);

        assertNotNull(csv);
        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("Request ID,Request Title,Category,Target Department,Register Number,Student Name"));
        assertTrue(csv.contains("100,Master Req 1,Academic,CSE,21CS001,Aarav Sharma,CSE,4th Year,A,s1@test.edu,Completed"));
        assertTrue(csv.contains("RCP-MASTER-001"));
    }

    @Test
    @DisplayName("Security: Non-admin users are rejected with AuthorizationException")
    public void testNonAdminCannotAccessReportsOrExportCsv() {
        assertThrows(AuthorizationException.class, () ->
                reportService.getRequestReport(100, studentUser));

        assertThrows(AuthorizationException.class, () ->
                reportService.getInstitutionalReport(studentUser));

        assertThrows(AuthorizationException.class, () ->
                reportService.exportSubmissionsCsv(100, studentUser));

        assertThrows(AuthorizationException.class, () ->
                reportService.exportAllSubmissionsCsv(studentUser));
    }

    @Test
    @DisplayName("Error handling: Requesting report for non-existent request ID throws ResourceNotFoundException")
    public void testMissingRequestThrowsNotFound() {
        when(requestDao.findByIdWithFields(999)).thenReturn(null);

        assertThrows(ResourceNotFoundException.class, () ->
                reportService.getRequestReport(999, adminUser));

        assertThrows(ResourceNotFoundException.class, () ->
                reportService.exportSubmissionsCsv(999, adminUser));
    }
}
