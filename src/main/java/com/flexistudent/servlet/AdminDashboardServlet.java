package com.flexistudent.servlet;

import com.flexistudent.dao.AuditLogDao;
import com.flexistudent.dao.InformationRequestDao;
import com.flexistudent.dao.StudentDao;
import com.flexistudent.dao.StudentSubmissionDao;
import com.flexistudent.model.AuditLog;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.model.enums.SubmissionStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Servlet providing aggregated summary metrics and statistics for Administrator dashboard.
 */
@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/api/admin/dashboard"})
public class AdminDashboardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final StudentDao studentDao;
    private final InformationRequestDao requestDao;
    private final StudentSubmissionDao submissionDao;
    private final AuditLogDao auditLogDao;

    public AdminDashboardServlet() {
        this(new StudentDao(), new InformationRequestDao(), new StudentSubmissionDao(), new AuditLogDao());
    }

    public AdminDashboardServlet(StudentDao studentDao, InformationRequestDao requestDao,
                                 StudentSubmissionDao submissionDao, AuditLogDao auditLogDao) {
        this.studentDao = studentDao;
        this.requestDao = requestDao;
        this.submissionDao = submissionDao;
        this.auditLogDao = auditLogDao;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        if (currentUser == null || !currentUser.isAdmin()) {
            sendError(resp, HttpServletResponse.SC_FORBIDDEN, "Access denied: Administrator privileges required.");
            return;
        }

        try {
            Map<String, Object> stats = new HashMap<>();

            // Student count
            stats.put("totalStudents", studentDao.findAll().size());

            // Requests breakdown
            List<InformationRequest> requests = requestDao.findAll();
            long draftCount = requests.stream().filter(r -> r.getStatus() == RequestStatus.DRAFT).count();
            long publishedCount = requests.stream().filter(r -> r.getStatus() == RequestStatus.PUBLISHED).count();
            long closedCount = requests.stream().filter(r -> r.getStatus() == RequestStatus.CLOSED).count();

            stats.put("totalRequests", requests.size());
            stats.put("draftRequests", draftCount);
            stats.put("publishedRequests", publishedCount);
            stats.put("closedRequests", closedCount);

            // Recent audit activity
            List<AuditLog> recentLogs = auditLogDao.findRecent(10);
            stats.put("recentActivity", recentLogs);

            sendSuccess(resp, stats);
        } catch (Exception e) {
            handleException(resp, e);
        }
    }
}
