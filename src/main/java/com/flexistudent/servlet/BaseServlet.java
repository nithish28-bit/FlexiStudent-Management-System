package com.flexistudent.servlet;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.flexistudent.dto.ApiResponse;
import com.flexistudent.exception.AuthenticationException;
import com.flexistudent.exception.AuthorizationException;
import com.flexistudent.exception.BusinessRuleException;
import com.flexistudent.exception.ResourceNotFoundException;
import com.flexistudent.exception.ValidationException;
import com.flexistudent.model.User;
import com.flexistudent.util.JsonUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

/**
 * Base abstract servlet providing standardized JSON serialization,
 * request parsing, session access, and unified error handling.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LoggerFactory.getLogger(BaseServlet.class);

    public static final String SESSION_USER_KEY = "CURRENT_USER";
    public static final String SESSION_CSRF_KEY = "CSRF_TOKEN";

    /**
     * Writes an ApiResponse JSON payload with the given HTTP status code.
     */
    protected void sendJsonResponse(HttpServletResponse resp, int statusCode, ApiResponse<?> payload) throws IOException {
        resp.setStatus(statusCode);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        String json = JsonUtil.toJson(payload);
        resp.getWriter().write(json);
    }

    /**
     * Sends HTTP 200 OK with data.
     */
    protected <T> void sendSuccess(HttpServletResponse resp, T data) throws IOException {
        sendJsonResponse(resp, HttpServletResponse.SC_OK, ApiResponse.ok(data));
    }

    /**
     * Sends HTTP 200 OK with custom message and data.
     */
    protected <T> void sendSuccess(HttpServletResponse resp, String message, T data) throws IOException {
        sendJsonResponse(resp, HttpServletResponse.SC_OK, ApiResponse.ok(message, data));
    }

    /**
     * Sends HTTP 201 Created with message and data.
     */
    protected <T> void sendCreated(HttpServletResponse resp, String message, T data) throws IOException {
        sendJsonResponse(resp, HttpServletResponse.SC_CREATED, ApiResponse.ok(message, data));
    }

    /**
     * Sends an error response with appropriate HTTP status code.
     */
    protected void sendError(HttpServletResponse resp, int statusCode, String message) throws IOException {
        sendJsonResponse(resp, statusCode, ApiResponse.error(message));
    }

    /**
     * Maps service layer exceptions to standardized HTTP status codes.
     */
    protected void handleException(HttpServletResponse resp, Exception e) throws IOException {
        if (e instanceof AuthenticationException) {
            sendError(resp, HttpServletResponse.SC_UNAUTHORIZED, e.getMessage());
        } else if (e instanceof AuthorizationException) {
            sendError(resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } else if (e instanceof ResourceNotFoundException) {
            sendError(resp, HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } else if (e instanceof ValidationException ve) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, ve.getMessage());
        } else if (e instanceof BusinessRuleException) {
            sendError(resp, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } else if (e instanceof IllegalArgumentException) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } else {
            LOGGER.error("Unhandled internal server error: {}", e.getMessage(), e);
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "An internal server error occurred.");
        }
    }

    /**
     * Deserializes request body into a typed Java class.
     */
    protected <T> T parseJsonBody(HttpServletRequest req, Class<T> clazz) throws IOException {
        String body = readRequestBody(req);
        if (body.isEmpty()) {
            throw new IllegalArgumentException("Request body cannot be empty");
        }
        try {
            return JsonUtil.fromJson(body, clazz);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Malformed JSON payload: " + e.getMessage());
        }
    }

    /**
     * Deserializes request body into a generic Map.
     */
    protected Map<String, Object> parseJsonMap(HttpServletRequest req) throws IOException {
        String body = readRequestBody(req);
        if (body.isEmpty()) {
            throw new IllegalArgumentException("Request body cannot be empty");
        }
        try {
            return JsonUtil.fromJson(body, new TypeReference<Map<String, Object>>() {});
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Malformed JSON payload: " + e.getMessage());
        }
    }

    /**
     * Reads the entire body stream from the request.
     */
    protected String readRequestBody(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString().trim();
    }

    /**
     * Extracts authenticated User entity from session.
     */
    protected User getAuthenticatedUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            Object obj = session.getAttribute(SESSION_USER_KEY);
            if (obj instanceof User user) {
                return user;
            }
        }
        return null;
    }

    /**
     * Extracts ID from request path or query parameter.
     */
    protected Integer parseIdParameter(HttpServletRequest req, String paramName) {
        String param = req.getParameter(paramName);
        if (param == null || param.trim().isEmpty()) {
            // Check path info: e.g. /123
            String pathInfo = req.getPathInfo();
            if (pathInfo != null && pathInfo.length() > 1) {
                String[] parts = pathInfo.substring(1).split("/");
                if (parts.length > 0 && parts[0].matches("\\d+")) {
                    return Integer.parseInt(parts[0]);
                }
            }
            return null;
        }
        try {
            return Integer.parseInt(param.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Parameter '" + paramName + "' must be a valid integer.");
        }
    }

    /**
     * Extracts client IP address safely considering proxy headers.
     */
    protected String getClientIp(HttpServletRequest req) {
        String xForwarded = req.getHeader("X-Forwarded-For");
        if (xForwarded != null && !xForwarded.isEmpty()) {
            return xForwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
