package com.flexistudent.servlet;

import com.flexistudent.dto.InstitutionalSummaryDto;
import com.flexistudent.dto.RequestReportDto;
import com.flexistudent.model.User;
import com.flexistudent.service.ReportService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Servlet handling administrative reporting, institutional compliance analytics,
 * and secure RFC 4180 CSV response exports.
 */
@WebServlet(name = "ReportServlet", urlPatterns = {"/api/reports/*"})
public class ReportServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final ReportService reportService;

    public ReportServlet() {
        this(new ReportService());
    }

    public ReportServlet(ReportService reportService) {
        this.reportService = reportService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        if (currentUser == null) {
            sendError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        if (!currentUser.isAdmin()) {
            sendError(resp, HttpServletResponse.SC_FORBIDDEN, "Access denied: Administrator privileges required.");
            return;
        }

        String path = req.getPathInfo();
        String action = req.getParameter("action");

        try {
            if ((path != null && (path.endsWith("/csv") || path.endsWith("/export"))) || "csv".equalsIgnoreCase(action)) {
                handleExportCsv(req, resp, currentUser);
            } else {
                handleGetReport(req, resp, currentUser);
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    private void handleGetReport(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer requestId = parseIdParameter(req, "requestId");
        if (requestId == null) {
            requestId = parseIdParameter(req, "id");
        }

        if (requestId != null) {
            RequestReportDto report = reportService.getRequestReport(requestId, currentUser);
            sendSuccess(resp, report);
        } else {
            InstitutionalSummaryDto institutionalReport = reportService.getInstitutionalReport(currentUser);
            sendSuccess(resp, institutionalReport);
        }
    }

    private void handleExportCsv(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer requestId = parseIdParameter(req, "requestId");
        if (requestId == null) {
            requestId = parseIdParameter(req, "id");
        }

        String csvData;
        String filename;

        if (requestId != null) {
            csvData = reportService.exportSubmissionsCsv(requestId, currentUser);
            filename = "flexistudent_request_" + requestId + "_responses.csv";
        } else {
            csvData = reportService.exportAllSubmissionsCsv(currentUser);
            filename = "flexistudent_all_submissions.csv";
        }

        resp.setContentType("text/csv; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.getWriter().write(csvData);
    }
}
