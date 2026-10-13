package com.flexistudent.servlet;

import com.flexistudent.dto.UserDto;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.model.Admin;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.Student;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.service.InformationRequestService;
import com.flexistudent.service.StudentService;
import com.flexistudent.service.SubmissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EndpointAuthorizationTest {

    @Mock
    private StudentService studentService;

    @Mock
    private InformationRequestService requestService;

    @Mock
    private SubmissionService submissionService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession session;

    private StringWriter responseWriter;
    private Admin adminUser;
    private Student student1;
    private Student student2;

    @BeforeEach
    public void setup() throws Exception {
        responseWriter = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(responseWriter));

        adminUser = new Admin(1, "admin", "hash", "admin@college.edu");
        student1 = new Student(2, "21cs001", "hash", "aarav@college.edu", "21CS001", "Aarav", "CSE", 4);
        student1.setStudentId(10);

        student2 = new Student(3, "21cs015", "hash", "ananya@college.edu", "21CS015", "Ananya", "CSE", 4);
        student2.setStudentId(20);
    }

    // --- StudentServlet Authorization Tests ---

    @Test
    @DisplayName("StudentServlet: Admin can view student directory (200 OK)")
    public void testAdminViewsDirectory() throws Exception {
        StudentServlet servlet = new StudentServlet(studentService);

        when(request.getPathInfo()).thenReturn("/directory");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(adminUser);
        when(studentService.getStudentsByDepartment(isNull(), eq(adminUser))).thenReturn(List.of(student1, student2));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(responseWriter.toString().contains("21CS001"));
    }

    @Test
    @DisplayName("StudentServlet: Student cannot view directory (403 Forbidden)")
    public void testStudentBlockedFromDirectory() throws Exception {
        StudentServlet servlet = new StudentServlet(studentService);

        when(request.getPathInfo()).thenReturn("/directory");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(student1);
        when(studentService.getStudentsByDepartment(isNull(), eq(student1)))
                .thenThrow(new AuthorizationException("Access denied: Only administrators can view directory."));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(responseWriter.toString().contains("Access denied"));
    }

    @Test
    @DisplayName("StudentServlet: Student can view own profile (200 OK)")
    public void testStudentViewsOwnProfile() throws Exception {
        StudentServlet servlet = new StudentServlet(studentService);

        when(request.getPathInfo()).thenReturn("/profile");
        when(request.getParameter("studentId")).thenReturn(null);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(student1);
        when(studentService.getStudentByUserId(2, student1)).thenReturn(student1);

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(responseWriter.toString().contains("Aarav"));
    }

    // --- InformationRequestServlet Authorization Tests ---

    @Test
    @DisplayName("InformationRequestServlet: Admin can create request (201 Created)")
    public void testAdminCreatesRequest() throws Exception {
        InformationRequestServlet servlet = new InformationRequestServlet(requestService);

        when(request.getPathInfo()).thenReturn("/");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(adminUser);

        String jsonBody = """
            {
                "title": "Semester Registration",
                "deadline": "2026-11-01 23:59:59",
                "fields": [{"fieldName": "electives", "fieldLabel": "Elective Choice", "fieldType": "text"}]
            }
            """;
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(jsonBody)));

        InformationRequest createdReq = new InformationRequest();
        createdReq.setRequestId(77);
        createdReq.setTitle("Semester Registration");
        when(requestService.createRequest(any(), any(), eq(adminUser))).thenReturn(createdReq);

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_CREATED);
        assertTrue(responseWriter.toString().contains("Semester Registration"));
    }

    @Test
    @DisplayName("InformationRequestServlet: Student cannot create request (403 Forbidden)")
    public void testStudentCannotCreateRequest() throws Exception {
        InformationRequestServlet servlet = new InformationRequestServlet(requestService);

        when(request.getPathInfo()).thenReturn("/");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(student1);

        String jsonBody = "{\"title\": \"Student Survey\", \"deadline\": \"2026-11-01 23:59:59\", \"fields\": []}";
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(jsonBody)));

        when(requestService.createRequest(any(), any(), eq(student1)))
                .thenThrow(new AuthorizationException("Access denied: Only administrators can create requests."));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(responseWriter.toString().contains("Access denied"));
    }

    // --- SubmissionServlet Authorization Tests ---

    @Test
    @DisplayName("SubmissionServlet: Student cannot submit on behalf of another student (403 Forbidden)")
    public void testStudentCannotSubmitForOther() throws Exception {
        SubmissionServlet servlet = new SubmissionServlet(submissionService, studentService);

        when(request.getPathInfo()).thenReturn("/");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(student1);
        when(studentService.getStudentByUserId(2, student1)).thenReturn(student1);

        String jsonBody = "{\"requestId\": 1, \"answers\": {\"room_type\": \"Single\"}}";
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(jsonBody)));

        when(submissionService.submitResponse(eq(1), eq(10), any(), eq(student1)))
                .thenThrow(new AuthorizationException("Access denied: You cannot submit responses on behalf of another student."));

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(responseWriter.toString().contains("Access denied"));
    }

    @Test
    @DisplayName("SubmissionServlet: Student submitting for self succeeds (201 Created)")
    public void testStudentSubmitsSelfSuccess() throws Exception {
        SubmissionServlet servlet = new SubmissionServlet(submissionService, studentService);

        when(request.getPathInfo()).thenReturn("/");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(student1);
        when(studentService.getStudentByUserId(2, student1)).thenReturn(student1);

        String jsonBody = "{\"requestId\": 1, \"answers\": {\"room_type\": \"Single\"}}";
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(jsonBody)));

        StudentSubmission sub = new StudentSubmission(88, 1, 10);
        sub.setReceiptId("RCP-20261013-SELF");
        when(submissionService.submitResponse(eq(1), eq(10), any(), eq(student1))).thenReturn(sub);

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_CREATED);
        assertTrue(responseWriter.toString().contains("RCP-20261013-SELF"));
    }
}
