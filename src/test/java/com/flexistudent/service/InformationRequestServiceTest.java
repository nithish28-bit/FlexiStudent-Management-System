package com.flexistudent.service;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.DynamicFieldDao;
import com.flexistudent.dao.InformationRequestDao;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.BusinessRuleException;
import com.flexistudent.exception.ValidationException;
import com.flexistudent.model.Admin;
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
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

@ExtendWith(MockitoExtension.class)
public class InformationRequestServiceTest {

    @Mock
    private InformationRequestDao requestDao;

    @Mock
    private DynamicFieldDao fieldDao;

    @Mock
    private AuditLogDao auditLogDao;

    private InformationRequestService requestService;

    private Admin adminUser;
    private Student studentUser;

    @BeforeEach
    public void setup() {
        requestService = new InformationRequestService(requestDao, fieldDao, auditLogDao);
        adminUser = new Admin(1, "admin", "hash", "admin@college.edu");
        studentUser = new Student(2, "21cs001", "hash", "aarav@college.edu", "21CS001", "Aarav", "CSE", 4);
    }

    @Test
    @DisplayName("Admin can create a valid information request with dynamic fields")
    public void testAdminCreatesRequestSuccess() {
        InformationRequest req = new InformationRequest();
        req.setTitle("Placement Registration");
        req.setDeadline(LocalDateTime.now().plusDays(10));

        DynamicField f1 = new DynamicField(null, null, "resume_url", "Resume Link", FieldType.URL, true, 1);
        when(requestDao.createWithFields(any())).thenReturn(true);

        InformationRequest created = requestService.createRequest(req, List.of(f1), adminUser);
        assertNotNull(created);
        assertEquals(RequestStatus.DRAFT, created.getStatus());
        assertEquals(1, created.getCreatedBy());
        verify(requestDao).createWithFields(req);
    }

    @Test
    @DisplayName("Student CANNOT create an information request (throws AuthorizationException)")
    public void testStudentCannotCreateRequest() {
        InformationRequest req = new InformationRequest();
        req.setTitle("Unauthorized Survey");
        req.setDeadline(LocalDateTime.now().plusDays(5));

        DynamicField f1 = new DynamicField(null, null, "text_input", "Input", FieldType.TEXT, true, 1);

        assertThrows(AuthorizationException.class, () ->
                requestService.createRequest(req, List.of(f1), studentUser));
    }

    @Test
    @DisplayName("Request creation validation fails on empty title, past deadline, or empty fields")
    public void testCreateRequestValidation() {
        // Missing title
        InformationRequest noTitle = new InformationRequest();
        noTitle.setDeadline(LocalDateTime.now().plusDays(5));
        DynamicField f1 = new DynamicField(null, null, "f", "L", FieldType.TEXT, true, 1);
        assertThrows(ValidationException.class, () -> requestService.createRequest(noTitle, List.of(f1), adminUser));

        // Past deadline
        InformationRequest pastDeadline = new InformationRequest();
        pastDeadline.setTitle("Expired");
        pastDeadline.setDeadline(LocalDateTime.now().minusDays(1));
        assertThrows(ValidationException.class, () -> requestService.createRequest(pastDeadline, List.of(f1), adminUser));

        // No fields
        InformationRequest noFields = new InformationRequest();
        noFields.setTitle("Empty Form");
        noFields.setDeadline(LocalDateTime.now().plusDays(5));
        assertThrows(ValidationException.class, () -> requestService.createRequest(noFields, List.of(), adminUser));
    }

    @Test
    @DisplayName("Publishing a request succeeds for valid draft with fields and future deadline")
    public void testPublishRequestSuccess() {
        InformationRequest draftReq = new InformationRequest();
        draftReq.setRequestId(10);
        draftReq.setTitle("Hostel Form");
        draftReq.setStatus(RequestStatus.DRAFT);
        draftReq.setDeadline(LocalDateTime.now().plusDays(10));
        draftReq.addField(new DynamicField(1, 10, "room", "Room", FieldType.TEXT, true, 1));

        when(requestDao.findByIdWithFields(10)).thenReturn(draftReq);
        when(requestDao.updateStatus(10, RequestStatus.PUBLISHED)).thenReturn(true);

        boolean published = requestService.publishRequest(10, adminUser);
        assertTrue(published);
        verify(requestDao).updateStatus(10, RequestStatus.PUBLISHED);
    }

    @Test
    @DisplayName("Publishing fails if request is not in DRAFT status or has no fields")
    public void testPublishRequestInvalidState() {
        InformationRequest alreadyPublished = new InformationRequest();
        alreadyPublished.setRequestId(11);
        alreadyPublished.setStatus(RequestStatus.PUBLISHED);
        alreadyPublished.setDeadline(LocalDateTime.now().plusDays(5));
        alreadyPublished.addField(new DynamicField(1, 11, "room", "Room", FieldType.TEXT, true, 1));

        when(requestDao.findByIdWithFields(11)).thenReturn(alreadyPublished);
        assertThrows(BusinessRuleException.class, () -> requestService.publishRequest(11, adminUser));

        InformationRequest noFields = new InformationRequest();
        noFields.setRequestId(12);
        noFields.setStatus(RequestStatus.DRAFT);
        noFields.setDeadline(LocalDateTime.now().plusDays(5));

        when(requestDao.findByIdWithFields(12)).thenReturn(noFields);
        assertThrows(BusinessRuleException.class, () -> requestService.publishRequest(12, adminUser));
    }

    @Test
    @DisplayName("Student cannot view DRAFT request; can view PUBLISHED request")
    public void testStudentVisibilityRules() {
        InformationRequest draftReq = new InformationRequest();
        draftReq.setRequestId(20);
        draftReq.setStatus(RequestStatus.DRAFT);

        when(requestDao.findByIdWithFields(20)).thenReturn(draftReq);
        assertThrows(AuthorizationException.class, () -> requestService.getRequestById(20, studentUser));

        InformationRequest publishedReq = new InformationRequest();
        publishedReq.setRequestId(21);
        publishedReq.setStatus(RequestStatus.PUBLISHED);

        when(requestDao.findByIdWithFields(21)).thenReturn(publishedReq);
        InformationRequest fetched = requestService.getRequestById(21, studentUser);
        assertNotNull(fetched);
    }
}
