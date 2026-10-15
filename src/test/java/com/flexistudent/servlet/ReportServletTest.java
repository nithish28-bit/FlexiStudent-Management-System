package com.flexistudent.servlet;

import com.flexistudent.dto.InstitutionalSummaryDto;
import com.flexistudent.dto.RequestReportDto;
import com.flexistudent.model.Admin;
import com.flexistudent.model.Student;
import com.flexistudent.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests verifying ReportServlet routing, authentication, authorization,
 * JSON response emission, and CSV stream delivery (Stage 7).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ReportServletTest {

    @Mock
    private ReportService reportService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession session;

    private ReportServlet reportServlet;
    private Admin adminUser;
    private Student studentUser;
    private StringWriter responseWriter;

    @BeforeEach
    public void setup() throws Exception {
        reportServlet = new ReportServlet(reportService);
        adminUser = new Admin(1, "admin", "hash", "admin@college.edu");
        studentUser = new Student(2, "21cs001", "hash", "student@college.edu", "21CS001", "Aarav", "CSE", 4);

        responseWriter = new StringWriter();
        lenient().when(response.getWriter()).thenReturn(new PrintWriter(responseWriter));
    }

    @Test
    @DisplayName("Admin requesting single request report receives 200 OK with report JSON")
    public void testGetSingleRequestReport() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(adminUser);
        when(request.getPathInfo()).thenReturn(null);
        when(request.getParameter("requestId")).thenReturn("100");

        RequestReportDto mockDto = new RequestReportDto();
        mockDto.setRequestId(100);
        mockDto.setTitle("Placement Registration");
        mockDto.setTotalEligible(50);
        mockDto.setSubmittedCount(30);

        when(reportService.getRequestReport(eq(100), eq(adminUser))).thenReturn(mockDto);

        reportServlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        String json = responseWriter.toString();
        assertTrue(json.contains("\"success\":true"));
        assertTrue(json.contains("\"requestId\":100"));
        assertTrue(json.contains("Placement Registration"));
        assertTrue(json.contains("\"totalEligible\":50"));
    }

    @Test
    @DisplayName("Admin requesting institutional report (no ID) receives 200 OK with institutional summary JSON")
    public void testGetInstitutionalReport() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(adminUser);
        when(request.getPathInfo()).thenReturn(null);
        when(request.getParameter("requestId")).thenReturn(null);
        when(request.getParameter("id")).thenReturn(null);

        InstitutionalSummaryDto mockSummary = new InstitutionalSummaryDto();
        mockSummary.setTotalRequests(5);
        mockSummary.setTotalCompletedSubmissions(42);

        when(reportService.getInstitutionalReport(eq(adminUser))).thenReturn(mockSummary);

        reportServlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        String json = responseWriter.toString();
        assertTrue(json.contains("\"success\":true"));
        assertTrue(json.contains("\"totalRequests\":5"));
        assertTrue(json.contains("\"totalCompletedSubmissions\":42"));
    }

    @Test
    @DisplayName("Admin requesting CSV export for a request receives text/csv with attachment disposition")
    public void testGetSingleRequestCsvExport() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(adminUser);
        when(request.getPathInfo()).thenReturn("/csv");
        when(request.getParameter("requestId")).thenReturn("100");

        String mockCsv = "\uFEFFRegister Number,Student Name,Status\r\n21CS001,Aarav Sharma,Completed\r\n";
        when(reportService.exportSubmissionsCsv(eq(100), eq(adminUser))).thenReturn(mockCsv);

        reportServlet.doGet(request, response);

        verify(response).setContentType("text/csv; charset=UTF-8");
        verify(response).setHeader("Content-Disposition", "attachment; filename=\"flexistudent_request_100_responses.csv\"");
        String output = responseWriter.toString();
        assertTrue(output.contains("Register Number,Student Name,Status"));
        assertTrue(output.contains("21CS001,Aarav Sharma,Completed"));
    }

    @Test
    @DisplayName("Admin requesting master CSV export receives text/csv with master filename")
    public void testGetMasterCsvExport() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(adminUser);
        when(request.getPathInfo()).thenReturn("/csv");
        when(request.getParameter("requestId")).thenReturn(null);
        when(request.getParameter("id")).thenReturn(null);

        String mockCsv = "\uFEFFRequest ID,Title,Register Number\r\n100,Placement,21CS001\r\n";
        when(reportService.exportAllSubmissionsCsv(eq(adminUser))).thenReturn(mockCsv);

        reportServlet.doGet(request, response);

        verify(response).setContentType("text/csv; charset=UTF-8");
        verify(response).setHeader("Content-Disposition", "attachment; filename=\"flexistudent_all_submissions.csv\"");
        String output = responseWriter.toString();
        assertTrue(output.contains("Request ID,Title,Register Number"));
    }

    @Test
    @DisplayName("Non-admin user requesting reports or CSV export is rejected with 403 Forbidden")
    public void testStudentRejectedWithForbidden() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(studentUser);

        reportServlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        verify(reportService, never()).getRequestReport(anyInt(), any());
        verify(reportService, never()).exportSubmissionsCsv(anyInt(), any());
    }

    @Test
    @DisplayName("Unauthenticated request is rejected with 401 Unauthorized")
    public void testUnauthenticatedRejectedWithUnauthorized() throws Exception {
        when(request.getSession(false)).thenReturn(null);

        reportServlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
}
