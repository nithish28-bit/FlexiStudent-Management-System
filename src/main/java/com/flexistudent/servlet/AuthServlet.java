package com.flexistudent.servlet;

import com.flexistudent.dto.UserDto;
import com.flexistudent.model.User;
import com.flexistudent.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Servlet handling authentication endpoints: login, logout, current session, and CSRF token retrieval.
 */
@WebServlet(name = "AuthServlet", urlPatterns = {"/api/auth/*"})
public class AuthServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final AuthService authService;

    public AuthServlet() {
        this.authService = new AuthService();
    }

    public AuthServlet(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null) {
            path = "";
        }

        try {
            switch (path) {
                case "/login" -> handleLogin(req, resp);
                case "/logout" -> handleLogout(req, resp);
                default -> sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Resource not found");
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null) {
            path = "";
        }

        try {
            switch (path) {
                case "/me" -> handleMe(req, resp);
                case "/csrf" -> handleCsrf(req, resp);
                default -> sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Resource not found");
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> body = parseJsonMap(req);
        String username = (String) body.get("username");
        String password = (String) body.get("password");
        String ip = getClientIp(req);

        // Authenticate via service
        UserDto userDto = authService.authenticate(username, password, ip);
        User userEntity = authService.getUserEntity(userDto.getUserId());

        // Session fixation protection: invalidate old session, create clean new session
        HttpSession oldSession = req.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession newSession = req.getSession(true);
        newSession.setAttribute(SESSION_USER_KEY, userEntity);

        // Issue cryptographically random CSRF token
        String csrfToken = UUID.randomUUID().toString();
        newSession.setAttribute(SESSION_CSRF_KEY, csrfToken);
        resp.setHeader("X-CSRF-Token", csrfToken);

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("user", userDto);
        responseData.put("csrfToken", csrfToken);

        sendSuccess(resp, "Login successful", responseData);
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        sendSuccess(resp, "Logged out successfully", null);
    }

    private void handleMe(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = getAuthenticatedUser(req);
        if (user == null) {
            sendError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Not logged in");
            return;
        }
        UserDto userDto = authService.getCurrentUserDto(user.getUserId());
        sendSuccess(resp, userDto);
    }

    private void handleCsrf(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(true);
        String token = (String) session.getAttribute(SESSION_CSRF_KEY);
        if (token == null) {
            token = UUID.randomUUID().toString();
            session.setAttribute(SESSION_CSRF_KEY, token);
        }
        resp.setHeader("X-CSRF-Token", token);
        sendSuccess(resp, Map.of("csrfToken", token));
    }
}
