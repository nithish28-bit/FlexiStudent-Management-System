package com.flexistudent.servlet;

import com.fasterxml.jackson.core.type.TypeReference;
import com.flexistudent.model.Student;
import com.flexistudent.model.StudentSubmission;
import com.flexistudent.model.User;
import com.flexistudent.service.StudentService;
import com.flexistudent.service.SubmissionService;
import com.flexistudent.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Servlet managing student submissions, answer recording, receipt lookups, and administrative verification.
 */
@WebServlet(name = "SubmissionServlet", urlPatterns = {"/api/submissions/*"})
public class SubmissionServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final SubmissionService submissionService;
    private final StudentService studentService;

    public SubmissionServlet() {
        this(new SubmissionService(), new StudentService());
    }

    public SubmissionServlet(SubmissionService submissionService, StudentService studentService) {
        this.submissionService = submissionService;
        this.studentService = studentService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        String path = req.getPathInfo();

        try {
            if (path == null || path.equals("/") || path.isEmpty()) {
                handleListSubmissions(req, resp, currentUser);
            } else if (path.startsWith("/receipt/")) {
                handleGetByReceipt(req, resp, currentUser, path.substring("/receipt/".length()));
            } else {
                handleGetSingleSubmission(req, resp, currentUser);
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        String path = req.getPathInfo();
        String action = req.getParameter("action");

        try {
            if (path == null || path.equals("/") || path.isEmpty()) {
                handleSubmitResponse(req, resp, currentUser);
            } else if (path.endsWith("/verify") || "verify".equalsIgnoreCase(action)) {
                handleVerifySubmission(req, resp, currentUser);
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Resource not found");
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    private void handleListSubmissions(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        if (currentUser.isStudent()) {
            Student student = studentService.getStudentByUserId(currentUser.getUserId(), currentUser);
            List<StudentSubmission> list = submissionService.getStudentSubmissions(student.getStudentId(), currentUser);
            sendSuccess(resp, list);
        } else {
            // Admin view: filter by requestId or studentId
            Integer requestId = parseIdParameter(req, "requestId");
            Integer studentId = parseIdParameter(req, "studentId");

            if (requestId != null) {
                sendSuccess(resp, submissionService.getRequestSubmissions(requestId, currentUser));
            } else if (studentId != null) {
                sendSuccess(resp, submissionService.getStudentSubmissions(studentId, currentUser));
            } else {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Must specify requestId or studentId to filter submissions");
            }
        }
    }

    private void handleGetSingleSubmission(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer submissionId = parseIdParameter(req, "id");
        if (submissionId == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid submission ID");
            return;
        }

        StudentSubmission sub = submissionService.getSubmissionById(submissionId, currentUser);
        sendSuccess(resp, sub);
    }

    private void handleGetByReceipt(HttpServletRequest req, HttpServletResponse resp, User currentUser, String receiptId) throws IOException {
        if (receiptId == null || receiptId.trim().isEmpty()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Receipt ID required");
            return;
        }
        StudentSubmission sub = submissionService.getSubmissionByReceiptId(receiptId.trim(), currentUser);
        sendSuccess(resp, sub);
    }

    private void handleSubmitResponse(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Map<String, Object> body = parseJsonMap(req);

        Object reqIdObj = body.get("requestId");
        if (reqIdObj == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "requestId is required");
            return;
        }
        int requestId = Integer.parseInt(String.valueOf(reqIdObj));

        // Determine student ID
        int studentId;
        if (currentUser.isStudent()) {
            Student student = studentService.getStudentByUserId(currentUser.getUserId(), currentUser);
            studentId = student.getStudentId();
        } else {
            Object stuIdObj = body.get("studentId");
            if (stuIdObj == null) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "studentId is required for admin submission");
                return;
            }
            studentId = Integer.parseInt(String.valueOf(stuIdObj));
        }

        // Parse answers dictionary
        Map<String, String> answers = null;
        if (body.containsKey("answers")) {
            String answersJson = JsonUtil.toJson(body.get("answers"));
            answers = JsonUtil.fromJson(answersJson, new TypeReference<Map<String, String>>() {});
        }

        StudentSubmission saved = submissionService.submitResponse(requestId, studentId, answers, currentUser);
        sendCreated(resp, "Response submitted successfully", saved);
    }

    private void handleVerifySubmission(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer submissionId = parseIdParameter(req, "id");
        if (submissionId == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing submission ID");
            return;
        }

        boolean verified = submissionService.verifySubmission(submissionId, currentUser);
        if (verified) {
            sendSuccess(resp, "Submission verified successfully", null);
        } else {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Failed to verify submission");
        }
    }
}
