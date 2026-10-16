package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.DynamicFieldDao;
import com.flexistudent.dao.InformationRequestDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.BusinessRuleException;
import com.flexistudent.exception.ResourceNotFoundException;
import com.flexistudent.exception.ValidationException;
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.RequestStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service managing Information Request lifecycle, targeting, and dynamic form definitions.
 */
public class InformationRequestService {

    private static final Logger LOGGER = LoggerFactory.getLogger(InformationRequestService.class);

    private final InformationRequestDao requestDao;
    private final DynamicFieldDao fieldDao;
    private final AuditLogDao auditLogDao;
    private final StudentDao studentDao;

    public InformationRequestService() {
        this(new InformationRequestDao(), new DynamicFieldDao(), new AuditLogDao(), new StudentDao());
    }

    public InformationRequestService(InformationRequestDao requestDao, DynamicFieldDao fieldDao, AuditLogDao auditLogDao) {
        this(requestDao, fieldDao, auditLogDao, new StudentDao());
    }

    public InformationRequestService(InformationRequestDao requestDao, DynamicFieldDao fieldDao,
                                     AuditLogDao auditLogDao, StudentDao studentDao) {
        this.requestDao = requestDao;
        this.fieldDao = fieldDao;
        this.auditLogDao = auditLogDao;
        this.studentDao = studentDao;
    }

    /**
     * Retrieves an information request with dynamic fields enforcing role-based visibility.
     */
    public InformationRequest getRequestById(int requestId, User currentUser) {
        requireAuthenticated(currentUser);

        InformationRequest req = requestDao.findByIdWithFields(requestId);
        if (req == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        // Students cannot view draft requests and can only view requests matching targeting criteria
        if (currentUser.isStudent()) {
            if (req.isDraft()) {
                throw new AuthorizationException("Students cannot view unpublished draft requests.");
            }
            Student student = (currentUser instanceof Student s && s.getDepartment() != null)
                    ? s : studentDao.findByUserId(currentUser.getUserId());
            if (student != null && !req.isApplicableTo(student.getDepartment(), student.getYearOfStudy())) {
                throw new AuthorizationException("Access denied: You are not eligible for this information request.");
            }
        }

        return req;
    }

    /**
     * Lists information requests based on user role and targeting filters.
     */
    public List<InformationRequest> getRequests(RequestStatus status, String department, String academicYear, User currentUser) {
        requireAuthenticated(currentUser);

        if (currentUser.isAdmin()) {
            return requestDao.findByFilters(status, department, academicYear);
        } else {
            // Student view: only published requests applicable to their department
            Student student = (currentUser instanceof Student s && s.getDepartment() != null)
                    ? s : studentDao.findByUserId(currentUser.getUserId());
            int studentId = student != null ? student.getStudentId() : currentUser.getUserId();
            String studentDept = student != null ? student.getDepartment() : "All";
            int studentYear = student != null ? student.getYearOfStudy() : 1;
            return requestDao.findOpenRequestsForStudent(studentId, studentDept, studentYear);
        }
    }

    /**
     * Creates a new Information Request along with its dynamic fields. Administrator only.
     */
    public InformationRequest createRequest(InformationRequest request, List<DynamicField> fields, User currentUser) {
        requireAdmin(currentUser, "create information requests");

        validateRequestParameters(request, fields);

        request.setCreatedBy(currentUser.getUserId());
        request.setStatus(RequestStatus.DRAFT);
        request.setFields(fields);

        boolean created = requestDao.createWithFields(request);
        if (!created) {
            throw new BusinessRuleException("Failed to persist information request with dynamic fields.");
        }

        auditLogDao.log(currentUser.getUserId(), "CREATE_REQUEST", "information_requests",
                request.getRequestId(), "Created request: " + request.getTitle(), null);
        LOGGER.info("Admin {} created InformationRequest ID: {}", currentUser.getUsername(), request.getRequestId());

        return request;
    }

    /**
     * Updates an existing draft Information Request along with its dynamic fields. Administrator only.
     */
    public InformationRequest updateRequest(int requestId, InformationRequest request, List<DynamicField> fields, User currentUser) {
        requireAdmin(currentUser, "update information requests");

        InformationRequest existing = requestDao.findByIdWithFields(requestId);
        if (existing == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        if (existing.getStatus() != RequestStatus.DRAFT) {
            throw new BusinessRuleException("Cannot edit request: Only DRAFT requests can be modified. Current status is " + existing.getStatus() + ".");
        }

        validateRequestParameters(request, fields);

        request.setRequestId(requestId);
        request.setStatus(RequestStatus.DRAFT);
        request.setFields(fields);

        boolean updated = requestDao.updateWithFields(request, fields);
        if (!updated) {
            throw new BusinessRuleException("Failed to update information request with dynamic fields.");
        }

        auditLogDao.log(currentUser.getUserId(), "UPDATE_REQUEST", "information_requests",
                requestId, "Updated request: " + request.getTitle(), null);
        LOGGER.info("Admin {} updated InformationRequest ID: {}", currentUser.getUsername(), requestId);

        return request;
    }

    /**
     * Publishes a draft information request, making it live for students. Administrator only.
     */
    public boolean publishRequest(int requestId, User currentUser) {
        requireAdmin(currentUser, "publish information requests");

        InformationRequest req = requestDao.findByIdWithFields(requestId);
        if (req == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        if (req.getStatus() != RequestStatus.DRAFT) {
            throw new BusinessRuleException("Cannot publish request: current status is " + req.getStatus());
        }

        if (req.isPastDeadline()) {
            throw new BusinessRuleException("Cannot publish request with an expired deadline.");
        }

        if (req.getFields().isEmpty()) {
            throw new BusinessRuleException("Cannot publish an information request with zero dynamic fields.");
        }

        boolean updated = requestDao.updateStatus(requestId, RequestStatus.PUBLISHED);
        if (updated) {
            auditLogDao.log(currentUser.getUserId(), "PUBLISH_REQUEST", "information_requests",
                    requestId, "Published request: " + req.getTitle(), null);
        }
        return updated;
    }

    /**
     * Closes an active request. Administrator only.
     */
    public boolean closeRequest(int requestId, User currentUser) {
        requireAdmin(currentUser, "close information requests");

        InformationRequest req = requestDao.findById(requestId);
        if (req == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        if (req.getStatus() == RequestStatus.CLOSED) {
            return true; // Already closed
        }

        boolean updated = requestDao.updateStatus(requestId, RequestStatus.CLOSED);
        if (updated) {
            auditLogDao.log(currentUser.getUserId(), "CLOSE_REQUEST", "information_requests",
                    requestId, "Closed request: " + req.getTitle(), null);
        }
        return updated;
    }

    /**
     * Deletes a request. Administrator only.
     */
    public boolean deleteRequest(int requestId, User currentUser) {
        requireAdmin(currentUser, "delete information requests");

        InformationRequest req = requestDao.findById(requestId);
        if (req == null) {
            throw new ResourceNotFoundException("Information request not found for ID: " + requestId);
        }

        boolean deleted = requestDao.delete(requestId);
        if (deleted) {
            auditLogDao.log(currentUser.getUserId(), "DELETE_REQUEST", "information_requests",
                    requestId, "Deleted request: " + req.getTitle(), null);
        }
        return deleted;
    }

    private void validateRequestParameters(InformationRequest req, List<DynamicField> fields) {
        List<String> errors = new ArrayList<>();

        if (req == null) {
            throw new ValidationException("Information request cannot be null.");
        }
        if (req.getTitle() == null || req.getTitle().trim().isEmpty()) {
            errors.add("Request title is required.");
        }
        if (req.getDeadline() == null) {
            errors.add("Request deadline is required.");
        } else if (req.getDeadline().isBefore(LocalDateTime.now())) {
            errors.add("Request deadline must be in the future.");
        }

        if (fields == null || fields.isEmpty()) {
            errors.add("At least one dynamic field is required for the request.");
        } else {
            for (int i = 0; i < fields.size(); i++) {
                DynamicField f = fields.get(i);
                if (f.getFieldName() == null || f.getFieldName().trim().isEmpty()) {
                    errors.add("Field at index " + i + " is missing field_name.");
                }
                if (f.getFieldLabel() == null || f.getFieldLabel().trim().isEmpty()) {
                    errors.add("Field at index " + i + " is missing field_label.");
                }
                if (f.getFieldType() == null) {
                    errors.add("Field at index " + i + " has an invalid field_type.");
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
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
}
