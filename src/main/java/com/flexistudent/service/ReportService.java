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
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.SubmissionAnswer;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.util.CsvUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.StringWriter;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Service managing administrative intelligence, compliance reporting,
 * per-request fulfillment metrics, department summaries, and secure CSV exports.
 */
public class ReportService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReportService.class);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final InformationRequestDao requestDao;
    private final StudentDao studentDao;
    private final StudentSubmissionDao submissionDao;
    private final AuditLogDao auditLogDao;

    public ReportService() {
        this(new InformationRequestDao(), new StudentDao(), new StudentSubmissionDao(), new AuditLogDao());
    }

    public ReportService(InformationRequestDao requestDao, StudentDao studentDao,
                         StudentSubmissionDao submissionDao, AuditLogDao auditLogDao) {
        this.requestDao = requestDao;
        this.studentDao = studentDao;
        this.submissionDao = submissionDao;
        this.auditLogDao = auditLogDao;
    }

    /**
     * Generates a comprehensive fulfillment and compliance report for a single Information Request.
     * Accessible to Administrators only.
     */
    public RequestReportDto getRequestReport(int requestId, User currentUser) {
        requireAdmin(currentUser, "view request compliance reports");

        InformationRequest request = requestDao.findByIdWithFields(requestId);
        if (request == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        List<Student> allStudents = studentDao.findAll();
        List<StudentSubmission> submissions = submissionDao.findByRequestIdWithAnswers(requestId);

        return buildRequestReport(request, allStudents, submissions);
    }

    /**
     * Generates college-wide institutional summary report across all information requests.
     * Accessible to Administrators only.
     */
    public InstitutionalSummaryDto getInstitutionalReport(User currentUser) {
        requireAdmin(currentUser, "view institutional analytics");

        List<InformationRequest> allRequests = requestDao.findAllWithFields();
        List<Student> allStudents = studentDao.findAll();

        InstitutionalSummaryDto summary = new InstitutionalSummaryDto();
        summary.setTotalRequests(allRequests.size());

        long published = allRequests.stream().filter(r -> r.getStatus() == RequestStatus.PUBLISHED).count();
        long drafts = allRequests.stream().filter(r -> r.getStatus() == RequestStatus.DRAFT).count();
        long closed = allRequests.stream().filter(r -> r.getStatus() == RequestStatus.CLOSED).count();

        summary.setPublishedRequests((int) published);
        summary.setDraftRequests((int) drafts);
        summary.setClosedRequests((int) closed);

        int totalEligible = 0;
        int totalCompleted = 0;
        int totalPending = 0;
        int totalVerified = 0;

        List<RequestReportDto> reportList = new ArrayList<>();
        for (InformationRequest req : allRequests) {
            List<StudentSubmission> submissions = submissionDao.findByRequestIdWithAnswers(req.getRequestId());
            RequestReportDto rep = buildRequestReport(req, allStudents, submissions);
            reportList.add(rep);

            totalEligible += rep.getTotalEligible();
            totalCompleted += rep.getSubmittedCount();
            totalPending += rep.getPendingCount();
            totalVerified += rep.getVerifiedCount();
        }

        summary.setTotalEligibleSubmissions(totalEligible);
        summary.setTotalCompletedSubmissions(totalCompleted);
        summary.setTotalPendingSubmissions(totalPending);
        summary.setTotalVerifiedSubmissions(totalVerified);
        summary.setOverallCompletionPercentage(totalEligible > 0
                ? Math.round(((double) totalCompleted / totalEligible) * 1000.0) / 10.0
                : 0.0);
        summary.setRequestReports(reportList);

        return summary;
    }

    /**
     * Generates a downloadable RFC 4180 compliant CSV document containing all student responses
     * and dynamic form answers for a given Information Request.
     * Defends against spreadsheet formula injection (CSV injection).
     */
    public String exportSubmissionsCsv(int requestId, User currentUser) {
        requireAdmin(currentUser, "export submission reports to CSV");

        InformationRequest request = requestDao.findByIdWithFields(requestId);
        if (request == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        List<DynamicField> dynamicFields = request.getFields();
        List<Student> allStudents = studentDao.findAll();
        List<StudentSubmission> submissions = submissionDao.findByRequestIdWithAnswers(requestId);

        // Map submissions by studentId
        Map<Integer, StudentSubmission> subMap = new HashMap<>();
        for (StudentSubmission s : submissions) {
            subMap.put(s.getStudentId(), s);
        }

        // Identify target students (eligible students + any student who submitted)
        Map<Integer, Student> targetStudentsMap = new HashMap<>();
        for (Student s : allStudents) {
            if (request.isApplicableTo(s.getDepartment(), s.getYearOfStudy())) {
                targetStudentsMap.put(s.getStudentId(), s);
            }
        }
        for (StudentSubmission sub : submissions) {
            if (!targetStudentsMap.containsKey(sub.getStudentId())) {
                Student s = studentDao.findById(sub.getStudentId());
                if (s != null) {
                    targetStudentsMap.put(s.getStudentId(), s);
                }
            }
        }

        List<Student> sortedStudents = new ArrayList<>(targetStudentsMap.values());
        sortedStudents.sort(Comparator.comparing(Student::getRegisterNumber, Comparator.nullsLast(String::compareToIgnoreCase)));

        // Column headers: core student profile + submission receipt/status + each dynamic field
        List<String> headers = new ArrayList<>();
        headers.add("Register Number");
        headers.add("Student Name");
        headers.add("Department");
        headers.add("Academic Year");
        headers.add("Section");
        headers.add("Email");
        headers.add("Submission Status");
        headers.add("Submitted At");
        headers.add("Receipt ID");
        headers.add("Verified");

        for (DynamicField df : dynamicFields) {
            String label = (df.getFieldLabel() != null && !df.getFieldLabel().trim().isEmpty())
                    ? df.getFieldLabel().trim()
                    : df.getFieldName();
            headers.add(label);
        }

        // Data rows
        List<List<String>> rows = new ArrayList<>();
        boolean isPastDeadline = request.isPastDeadline();

        for (Student stu : sortedStudents) {
            StudentSubmission sub = subMap.get(stu.getStudentId());
            List<String> row = new ArrayList<>();

            row.add(stu.getRegisterNumber() != null ? stu.getRegisterNumber() : "");
            row.add(stu.getFullName() != null ? stu.getFullName() : "");
            row.add(stu.getDepartment() != null ? stu.getDepartment() : "");
            row.add(stu.getYearOfStudy() > 0 ? (stu.getYearOfStudy() + "th Year") : "");
            row.add(stu.getSection() != null ? stu.getSection() : "");
            row.add(stu.getEmail() != null ? stu.getEmail() : "");

            if (sub != null && sub.isCompleted()) {
                row.add("Completed");
                row.add(sub.getSubmittedAt() != null ? sub.getSubmittedAt().format(DATE_TIME_FORMATTER) : "");
                row.add(sub.getReceiptId() != null ? sub.getReceiptId() : "");
                row.add(sub.isVerified() ? "YES" : "NO");

                // Dynamic field answers
                Map<Integer, String> fieldAnswersById = new HashMap<>();
                Map<String, String> fieldAnswersByName = new HashMap<>();
                for (SubmissionAnswer a : sub.getAnswers()) {
                    if (a.getFieldId() != null) {
                        fieldAnswersById.put(a.getFieldId(), a.getResponseValue());
                    }
                    if (a.getFieldName() != null) {
                        fieldAnswersByName.put(a.getFieldName().toLowerCase(), a.getResponseValue());
                    }
                }

                for (DynamicField df : dynamicFields) {
                    String answer = null;
                    if (df.getFieldId() != null && fieldAnswersById.containsKey(df.getFieldId())) {
                        answer = fieldAnswersById.get(df.getFieldId());
                    } else if (df.getFieldName() != null && fieldAnswersByName.containsKey(df.getFieldName().toLowerCase())) {
                        answer = fieldAnswersByName.get(df.getFieldName().toLowerCase());
                    }
                    row.add(answer != null ? answer : "");
                }
            } else {
                row.add(isPastDeadline ? "Overdue" : "Pending");
                row.add(""); // Submitted At
                row.add(""); // Receipt ID
                row.add("NO"); // Verified

                // Empty answers for unsubmitted fields
                for (int i = 0; i < dynamicFields.size(); i++) {
                    row.add("");
                }
            }

            rows.add(row);
        }

        StringWriter writer = new StringWriter();
        try {
            CsvUtil.writeCsv(headers, rows, writer);
        } catch (IOException e) {
            LOGGER.error("Error writing CSV document for request ID {}: {}", requestId, e.getMessage());
            throw new RuntimeException("Failed to generate CSV export", e);
        }

        auditLogDao.log(currentUser.getUserId(), "EXPORT_CSV", "information_requests",
                requestId, "Exported CSV responses for request: " + request.getTitle(), null);
        LOGGER.info("Admin {} exported CSV responses for request ID: {}", currentUser.getUsername(), requestId);

        return writer.toString();
    }

    /**
     * Generates a master CSV document containing all student submissions across all information requests.
     */
    public String exportAllSubmissionsCsv(User currentUser) {
        requireAdmin(currentUser, "export master submissions CSV");

        List<InformationRequest> allRequests = requestDao.findAll();
        Map<Integer, InformationRequest> reqMap = allRequests.stream()
                .collect(Collectors.toMap(InformationRequest::getRequestId, r -> r, (r1, r2) -> r1));

        List<Student> allStudents = studentDao.findAll();
        Map<Integer, Student> studentMap = allStudents.stream()
                .collect(Collectors.toMap(Student::getStudentId, s -> s, (s1, s2) -> s1));

        List<String> headers = List.of(
                "Request ID", "Request Title", "Category", "Target Department",
                "Register Number", "Student Name", "Student Department", "Year of Study", "Section", "Email",
                "Submission Status", "Submitted At", "Receipt ID", "Verified"
        );

        List<List<String>> rows = new ArrayList<>();
        for (InformationRequest req : allRequests) {
            List<StudentSubmission> submissions = submissionDao.findByRequestId(req.getRequestId());
            for (StudentSubmission sub : submissions) {
                Student stu = studentMap.get(sub.getStudentId());
                if (stu == null) {
                    stu = studentDao.findById(sub.getStudentId());
                }

                List<String> row = new ArrayList<>();
                row.add(String.valueOf(req.getRequestId()));
                row.add(req.getTitle() != null ? req.getTitle() : "");
                row.add(req.getCategory() != null ? req.getCategory() : "");
                row.add(req.getDepartment() != null ? req.getDepartment() : "");

                row.add(stu != null && stu.getRegisterNumber() != null ? stu.getRegisterNumber() : "");
                row.add(stu != null && stu.getFullName() != null ? stu.getFullName() : "");
                row.add(stu != null && stu.getDepartment() != null ? stu.getDepartment() : "");
                row.add(stu != null && stu.getYearOfStudy() > 0 ? (stu.getYearOfStudy() + "th Year") : "");
                row.add(stu != null && stu.getSection() != null ? stu.getSection() : "");
                row.add(stu != null && stu.getEmail() != null ? stu.getEmail() : "");

                row.add(sub.isCompleted() ? "Completed" : (req.isPastDeadline() ? "Overdue" : "Pending"));
                row.add(sub.getSubmittedAt() != null ? sub.getSubmittedAt().format(DATE_TIME_FORMATTER) : "");
                row.add(sub.getReceiptId() != null ? sub.getReceiptId() : "");
                row.add(sub.isVerified() ? "YES" : "NO");

                rows.add(row);
            }
        }

        StringWriter writer = new StringWriter();
        try {
            CsvUtil.writeCsv(headers, rows, writer);
        } catch (IOException e) {
            LOGGER.error("Error generating master CSV document: {}", e.getMessage());
            throw new RuntimeException("Failed to generate master CSV export", e);
        }

        auditLogDao.log(currentUser.getUserId(), "EXPORT_MASTER_CSV", "student_submissions",
                0, "Exported master CSV of all student submissions", null);
        LOGGER.info("Admin {} exported master CSV document", currentUser.getUsername());

        return writer.toString();
    }

    private RequestReportDto buildRequestReport(InformationRequest request, List<Student> allStudents, List<StudentSubmission> submissions) {
        RequestReportDto dto = new RequestReportDto();
        dto.setRequestId(request.getRequestId());
        dto.setTitle(request.getTitle());
        dto.setCategory(request.getCategory());
        dto.setDepartment(request.getDepartment());
        dto.setAcademicYear(request.getAcademicYear());
        dto.setTargetGroup(request.getTargetGroup());
        dto.setDeadline(request.getDeadline());
        dto.setStatus(request.getStatus());
        dto.setPastDeadline(request.isPastDeadline());
        dto.setFieldCount(request.getFields() != null ? request.getFields().size() : 0);

        // Filter eligible students
        List<Student> eligibleStudents = allStudents.stream()
                .filter(s -> request.isApplicableTo(s.getDepartment(), s.getYearOfStudy()))
                .toList();

        int totalEligible = eligibleStudents.size();

        // Submissions map
        Map<Integer, StudentSubmission> subMap = new HashMap<>();
        for (StudentSubmission s : submissions) {
            subMap.put(s.getStudentId(), s);
        }

        long completedCount = submissions.stream().filter(StudentSubmission::isCompleted).count();
        long verifiedCount = submissions.stream().filter(s -> s.isCompleted() && s.isVerified()).count();
        int pendingCount = Math.max(0, totalEligible - (int) completedCount);

        dto.setTotalEligible(totalEligible);
        dto.setSubmittedCount((int) completedCount);
        dto.setPendingCount(pendingCount);
        dto.setVerifiedCount((int) verifiedCount);
        dto.setCompletionPercentage(totalEligible > 0
                ? Math.round(((double) completedCount / totalEligible) * 1000.0) / 10.0
                : 0.0);

        // Group by department
        Map<String, List<Student>> byDept = eligibleStudents.stream()
                .collect(Collectors.groupingBy(
                        s -> (s.getDepartment() != null && !s.getDepartment().trim().isEmpty())
                                ? s.getDepartment().trim()
                                : "General",
                        TreeMap::new,
                        Collectors.toList()
                ));

        List<DepartmentSummaryDto> deptSummaries = new ArrayList<>();
        for (Map.Entry<String, List<Student>> entry : byDept.entrySet()) {
            String deptName = entry.getKey();
            List<Student> deptStudents = entry.getValue();

            int deptEligible = deptStudents.size();
            long deptSubmitted = deptStudents.stream()
                    .filter(s -> subMap.containsKey(s.getStudentId()) && subMap.get(s.getStudentId()).isCompleted())
                    .count();
            long deptVerified = deptStudents.stream()
                    .filter(s -> subMap.containsKey(s.getStudentId()) && subMap.get(s.getStudentId()).isCompleted() && subMap.get(s.getStudentId()).isVerified())
                    .count();

            deptSummaries.add(new DepartmentSummaryDto(deptName, deptEligible, (int) deptSubmitted, (int) deptVerified));
        }

        dto.setDepartmentSummaries(deptSummaries);
        return dto;
    }

    private void requireAdmin(User user, String actionDescription) {
        if (user == null) {
            throw new AuthorizationException("Authentication required.");
        }
        if (!user.isAdmin()) {
            throw new AuthorizationException("Access denied: Only administrators can " + actionDescription + ".");
        }
    }
}
