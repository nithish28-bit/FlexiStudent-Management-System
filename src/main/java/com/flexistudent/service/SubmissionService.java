package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.InformationRequestDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.dao.StudentSubmissionDao;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.BusinessRuleException;
import com.flexistudent.exception.ResourceNotFoundException;
import com.flexistudent.exception.ValidationException;
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.SubmissionAnswer;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.model.enums.SubmissionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Service orchestrating form response validation, deadline enforcement,
 * atomic submission processing, and verification.
 */
public class SubmissionService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SubmissionService.class);

    private final StudentSubmissionDao submissionDao;
    private final InformationRequestDao requestDao;
    private final StudentDao studentDao;
    private final AuditLogDao auditLogDao;

    public SubmissionService() {
        this(new StudentSubmissionDao(), new InformationRequestDao(), new StudentDao(), new AuditLogDao());
    }

    public SubmissionService(StudentSubmissionDao submissionDao, InformationRequestDao requestDao,
                             StudentDao studentDao, AuditLogDao auditLogDao) {
        this.submissionDao = submissionDao;
        this.requestDao = requestDao;
        this.studentDao = studentDao;
        this.auditLogDao = auditLogDao;
    }

    /**
     * Retrieves submission by ID enforcing role ownership or admin permissions.
     */
    public StudentSubmission getSubmissionById(int submissionId, User currentUser) {
        requireAuthenticated(currentUser);

        StudentSubmission sub = submissionDao.findByIdWithAnswers(submissionId);
        if (sub == null) {
            throw new ResourceNotFoundException("Submission not found for ID: " + submissionId);
        }

        enforceSubmissionOwnershipOrAdmin(sub, currentUser, "view this submission");
        return sub;
    }

    /**
     * Retrieves submission by verifiable receipt ID.
     */
    public StudentSubmission getSubmissionByReceiptId(String receiptId, User currentUser) {
        requireAuthenticated(currentUser);

        StudentSubmission sub = submissionDao.findByReceiptId(receiptId);
        if (sub == null) {
            throw new ResourceNotFoundException("Submission not found for receipt ID: " + receiptId);
        }

        enforceSubmissionOwnershipOrAdmin(sub, currentUser, "view this receipt");
        return sub;
    }

    /**
     * Lists submissions for a student.
     */
    public List<StudentSubmission> getStudentSubmissions(int studentId, User currentUser) {
        requireAuthenticated(currentUser);

        Student targetStudent = studentDao.findById(studentId);
        if (targetStudent == null) {
            throw new ResourceNotFoundException("Student not found for ID: " + studentId);
        }

        if (!currentUser.isAdmin() && !currentUser.getUserId().equals(targetStudent.getUserId())) {
            throw new AuthorizationException("Access denied: You can only view your own submissions.");
        }

        return submissionDao.findByStudentId(studentId);
    }

    /**
     * Lists all submissions for an information request. Administrator only.
     */
    public List<StudentSubmission> getRequestSubmissions(int requestId, User currentUser) {
        requireAdmin(currentUser, "view request submissions");
        return submissionDao.findByRequestId(requestId);
    }

    /**
     * Submits student responses for an Information Request:
     * 1. Validates request status is Published and deadline is unexpired.
     * 2. Prevents duplicate completed submissions.
     * 3. Validates required fields, data formats, and select options on the server.
     * 4. Saves submission envelope and all answers atomically in a single database transaction.
     */
    public StudentSubmission submitResponse(int requestId, int studentId, Map<String, String> answersMap, User currentUser) {
        requireAuthenticated(currentUser);

        Student targetStudent = studentDao.findById(studentId);
        if (targetStudent == null) {
            throw new ResourceNotFoundException("Student not found for ID: " + studentId);
        }

        // Enforce that a student user can only submit for themselves
        if (!currentUser.isAdmin() && !currentUser.getUserId().equals(targetStudent.getUserId())) {
            throw new AuthorizationException("Access denied: You cannot submit responses on behalf of another student.");
        }

        // 1. Validate Information Request existence & status
        InformationRequest req = requestDao.findByIdWithFields(requestId);
        if (req == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        if (req.getStatus() != RequestStatus.PUBLISHED) {
            throw new BusinessRuleException("Cannot submit response: Form is currently " + req.getStatus() + ".");
        }

        if (req.isPastDeadline()) {
            throw new BusinessRuleException("Cannot submit response: Submission deadline has passed on " + req.getDeadline() + ".");
        }

        // Enforce student targeting eligibility
        if (!currentUser.isAdmin() && !req.isApplicableTo(targetStudent.getDepartment(), targetStudent.getYearOfStudy())) {
            throw new AuthorizationException("Access denied: You are not eligible to submit this information request.");
        }

        // 2. Prevent duplicate completed submissions
        StudentSubmission existing = submissionDao.findByRequestAndStudent(requestId, studentId);
        if (existing != null && existing.isCompleted()) {
            throw new BusinessRuleException("You have already submitted this form under receipt: " + existing.getReceiptId());
        }

        // 3. Server-side validation of dynamic answers & field ownership
        List<DynamicField> fields = req.getFields();
        List<String> validationErrors = new ArrayList<>();
        List<SubmissionAnswer> answersToSave = new ArrayList<>();

        // Validate field ownership: submitted keys must belong to this request
        Set<String> allowedFieldKeys = new HashSet<>();
        for (DynamicField field : fields) {
            if (field.getFieldName() != null) {
                allowedFieldKeys.add(field.getFieldName().toLowerCase());
            }
            if (field.getFieldId() != null) {
                allowedFieldKeys.add(String.valueOf(field.getFieldId()));
            }
        }

        if (answersMap != null) {
            for (String submittedKey : answersMap.keySet()) {
                if (!allowedFieldKeys.contains(submittedKey.toLowerCase())) {
                    validationErrors.add("Field '" + submittedKey + "' does not belong to this information request.");
                }
            }
        }

        for (DynamicField field : fields) {
            // Find user response by either fieldName or fieldId
            String value = null;
            if (answersMap != null) {
                value = answersMap.get(field.getFieldName());
                if (value == null) {
                    value = answersMap.get(String.valueOf(field.getFieldId()));
                }
            }

            // Validate field constraints
            String err = field.validateValue(value);
            if (err != null) {
                validationErrors.add(err);
            } else {
                SubmissionAnswer answer = new SubmissionAnswer(null, field.getFieldId(), value != null ? value.trim() : "");
                answer.setFieldName(field.getFieldName());
                answer.setFieldLabel(field.getFieldLabel());
                answer.setFieldType(field.getFieldType());
                answersToSave.add(answer);
            }
        }

        if (!validationErrors.isEmpty()) {
            throw new ValidationException(validationErrors);
        }

        // 4. Atomic transaction via DAO
        StudentSubmission submission = existing != null ? existing : new StudentSubmission();
        submission.setRequestId(requestId);
        submission.setStudentId(studentId);
        submission.markCompleted();

        boolean success = submissionDao.submitWithAnswers(submission, answersToSave);
        if (!success) {
            throw new BusinessRuleException("Failed to save submission responses. Transaction rolled back.");
        }

        // 5. Audit log (without logging sensitive answers)
        auditLogDao.log(currentUser.getUserId(), "SUBMIT_RESPONSE", "student_submissions",
                submission.getSubmissionId(),
                "Form submission recorded for request ID: " + requestId + " with receipt: " + submission.getReceiptId(), null);

        LOGGER.info("Student {} submitted response to request ID: {} -> Receipt: {}",
                targetStudent.getRegisterNumber(), requestId, submission.getReceiptId());

        submission.setAnswers(answersToSave);
        return submission;
    }

    /**
     * Marks a student submission as verified. Administrator only.
     */
    public boolean verifySubmission(int submissionId, User currentUser) {
        requireAdmin(currentUser, "verify submissions");

        StudentSubmission sub = submissionDao.findById(submissionId);
        if (sub == null) {
            throw new ResourceNotFoundException("Submission not found for ID: " + submissionId);
        }

        if (!sub.isCompleted()) {
            throw new BusinessRuleException("Cannot verify a pending or incomplete submission.");
        }

        boolean verified = submissionDao.verifySubmission(submissionId, currentUser.getUserId());
        if (verified) {
            auditLogDao.log(currentUser.getUserId(), "VERIFY_SUBMISSION", "student_submissions",
                    submissionId, "Verified submission receipt: " + sub.getReceiptId(), null);
        }
        return verified;
    }

    private void requireAuthenticated(User user) {
        if (user == null) {
            throw new AuthorizationException("Authentication required.");
        }
    }

    private void requireAdmin(User user, String actionDescription) {
        requireAuthenticated(user);
        if (!user.isAdmin()) {
            throw new AuthorizationException("Access denied: Only administrators can " + actionDescription + ".");
        }
    }

    private void enforceSubmissionOwnershipOrAdmin(StudentSubmission sub, User currentUser, String actionDescription) {
        if (currentUser.isAdmin()) {
            return;
        }
        Student student = studentDao.findById(sub.getStudentId());
        if (student == null || !currentUser.getUserId().equals(student.getUserId())) {
            throw new AuthorizationException("Access denied: You are not authorized to " + actionDescription + ".");
        }
    }
}
