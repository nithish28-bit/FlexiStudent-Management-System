package com.flexistudent.servlet;

import com.fasterxml.jackson.core.type.TypeReference;
import com.flexistudent.model.DynamicField;
import com.flexistudent.model.InformationRequest;
import com.flexistudent.model.User;
import com.flexistudent.model.enums.RequestStatus;
import com.flexistudent.service.InformationRequestService;
import com.flexistudent.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Servlet managing information requests and form lifecycle endpoints.
 */
@WebServlet(name = "InformationRequestServlet", urlPatterns = {"/api/requests/*"})
public class InformationRequestServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final InformationRequestService requestService;

    public InformationRequestServlet() {
        this.requestService = new InformationRequestService();
    }

    public InformationRequestServlet(InformationRequestService requestService) {
        this.requestService = requestService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        String path = req.getPathInfo();
        String idParam = req.getParameter("id");

        try {
            if ((path != null && !path.equals("/") && !path.isEmpty()) || idParam != null) {
                handleGetSingleRequest(req, resp, currentUser);
            } else {
                handleListRequests(req, resp, currentUser);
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
            // Check specific actions first before falling back to creation
            if ("publish".equalsIgnoreCase(action) || (path != null && path.endsWith("/publish"))) {
                handlePublishRequest(req, resp, currentUser);
            } else if ("close".equalsIgnoreCase(action) || (path != null && path.endsWith("/close"))) {
                handleCloseRequest(req, resp, currentUser);
            } else if ("update".equalsIgnoreCase(action) || (path != null && path.endsWith("/update"))) {
                handleUpdateRequest(req, resp, currentUser);
            } else if (path == null || path.equals("/") || path.isEmpty()) {
                handleCreateRequest(req, resp, currentUser);
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Resource not found");
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        try {
            handleUpdateRequest(req, resp, currentUser);
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        try {
            Integer requestId = parseIdParameter(req, "id");
            if (requestId == null) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing request ID");
                return;
            }
            boolean deleted = requestService.deleteRequest(requestId, currentUser);
            if (deleted) {
                sendSuccess(resp, "Request deleted successfully", null);
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Request not found");
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    private void handleListRequests(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        String statusStr = req.getParameter("status");
        RequestStatus status = statusStr != null ? RequestStatus.fromString(statusStr) : null;
        String department = req.getParameter("department");
        String academicYear = req.getParameter("academicYear");

        List<InformationRequest> list = requestService.getRequests(status, department, academicYear, currentUser);
        sendSuccess(resp, list);
    }

    private void handleGetSingleRequest(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer requestId = parseIdParameter(req, "id");
        if (requestId == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid or missing request ID");
            return;
        }

        InformationRequest request = requestService.getRequestById(requestId, currentUser);
        sendSuccess(resp, request);
    }

    private void handleCreateRequest(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Map<String, Object> body = parseJsonMap(req);

        // Check if action was passed in the JSON body instead of query string
        String bodyAction = (String) body.get("action");
        if ("publish".equalsIgnoreCase(bodyAction)) {
            Integer id = body.get("id") != null ? Integer.parseInt(String.valueOf(body.get("id"))) :
                         body.get("requestId") != null ? Integer.parseInt(String.valueOf(body.get("requestId"))) : null;
            if (id == null) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing request ID");
                return;
            }
            boolean published = requestService.publishRequest(id, currentUser);
            if (published) {
                sendSuccess(resp, "Request published successfully", null);
            } else {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Failed to publish request");
            }
            return;
        } else if ("close".equalsIgnoreCase(bodyAction)) {
            Integer id = body.get("id") != null ? Integer.parseInt(String.valueOf(body.get("id"))) :
                         body.get("requestId") != null ? Integer.parseInt(String.valueOf(body.get("requestId"))) : null;
            if (id == null) {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing request ID");
                return;
            }
            boolean closed = requestService.closeRequest(id, currentUser);
            if (closed) {
                sendSuccess(resp, "Request closed successfully", null);
            } else {
                sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Failed to close request");
            }
            return;
        }

        InformationRequest request = new InformationRequest();
        request.setTitle((String) body.get("title"));
        request.setDescription((String) body.get("description"));
        if (body.get("department") != null) {
            request.setDepartment((String) body.get("department"));
        }
        if (body.get("academicYear") != null) {
            request.setAcademicYear((String) body.get("academicYear"));
        }
        if (body.get("targetGroup") != null) {
            request.setTargetGroup((String) body.get("targetGroup"));
        }
        if (body.get("category") != null) {
            request.setCategory((String) body.get("category"));
        }

        String deadlineStr = (String) body.get("deadline");
        if (deadlineStr != null && !deadlineStr.trim().isEmpty()) {
            try {
                request.setDeadline(LocalDateTime.parse(deadlineStr.replace(" ", "T")));
            } catch (Exception e) {
                request.setDeadline(LocalDateTime.now().plusDays(7));
            }
        }

        // Parse embedded fields list
        List<DynamicField> fields = null;
        if (body.containsKey("fields")) {
            String fieldsJson = JsonUtil.toJson(body.get("fields"));
            fields = JsonUtil.fromJson(fieldsJson, new TypeReference<List<DynamicField>>() {});
        }

        InformationRequest created = requestService.createRequest(request, fields, currentUser);

        // If client requested immediate publishing upon creation
        String requestedStatus = (String) body.get("status");
        if (requestedStatus != null && "PUBLISHED".equalsIgnoreCase(requestedStatus)) {
            requestService.publishRequest(created.getRequestId(), currentUser);
            created.setStatus(RequestStatus.PUBLISHED);
        }

        sendCreated(resp, "Information request created successfully", created);
    }

    private void handlePublishRequest(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer requestId = parseIdParameter(req, "id");
        if (requestId == null) {
            String bodyStr = readRequestBody(req);
            if (!bodyStr.isEmpty()) {
                try {
                    Map<String, Object> body = JsonUtil.fromJson(bodyStr, new TypeReference<Map<String, Object>>() {});
                    if (body.containsKey("id")) {
                        requestId = Integer.parseInt(String.valueOf(body.get("id")));
                    } else if (body.containsKey("requestId")) {
                        requestId = Integer.parseInt(String.valueOf(body.get("requestId")));
                    }
                } catch (Exception ignored) {
                }
            }
        }
        if (requestId == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing request ID");
            return;
        }
        boolean published = requestService.publishRequest(requestId, currentUser);
        if (published) {
            sendSuccess(resp, "Request published successfully", null);
        } else {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Failed to publish request");
        }
    }

    private void handleCloseRequest(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer requestId = parseIdParameter(req, "id");
        if (requestId == null) {
            String bodyStr = readRequestBody(req);
            if (!bodyStr.isEmpty()) {
                try {
                    Map<String, Object> body = JsonUtil.fromJson(bodyStr, new TypeReference<Map<String, Object>>() {});
                    if (body.containsKey("id")) {
                        requestId = Integer.parseInt(String.valueOf(body.get("id")));
                    } else if (body.containsKey("requestId")) {
                        requestId = Integer.parseInt(String.valueOf(body.get("requestId")));
                    }
                } catch (Exception ignored) {
                }
            }
        }
        if (requestId == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing request ID");
            return;
        }
        boolean closed = requestService.closeRequest(requestId, currentUser);
        if (closed) {
            sendSuccess(resp, "Request closed successfully", null);
        } else {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Failed to close request");
        }
    }

    private void handleUpdateRequest(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Map<String, Object> body = parseJsonMap(req);

        Integer requestId = parseIdParameter(req, "id");
        if (requestId == null && body.containsKey("id")) {
            requestId = Integer.parseInt(String.valueOf(body.get("id")));
        }
        if (requestId == null && body.containsKey("requestId")) {
            requestId = Integer.parseInt(String.valueOf(body.get("requestId")));
        }

        if (requestId == null) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing request ID for update");
            return;
        }

        InformationRequest request = new InformationRequest();
        request.setRequestId(requestId);
        request.setTitle((String) body.get("title"));
        request.setDescription((String) body.get("description"));
        if (body.get("department") != null) {
            request.setDepartment((String) body.get("department"));
        }
        if (body.get("academicYear") != null) {
            request.setAcademicYear((String) body.get("academicYear"));
        }
        if (body.get("targetGroup") != null) {
            request.setTargetGroup((String) body.get("targetGroup"));
        }
        if (body.get("category") != null) {
            request.setCategory((String) body.get("category"));
        }

        String deadlineStr = (String) body.get("deadline");
        if (deadlineStr != null && !deadlineStr.trim().isEmpty()) {
            try {
                request.setDeadline(LocalDateTime.parse(deadlineStr.replace(" ", "T")));
            } catch (Exception e) {
                request.setDeadline(LocalDateTime.now().plusDays(7));
            }
        }

        // Parse dynamic fields list
        List<DynamicField> fields = null;
        if (body.containsKey("fields")) {
            String fieldsJson = JsonUtil.toJson(body.get("fields"));
            fields = JsonUtil.fromJson(fieldsJson, new TypeReference<List<DynamicField>>() {});
        }

        InformationRequest updated = requestService.updateRequest(requestId, request, fields, currentUser);
        sendSuccess(resp, "Information request updated successfully", updated);
    }
}
