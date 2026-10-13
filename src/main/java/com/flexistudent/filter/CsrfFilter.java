package com.flexistudent.filter;

import com.flexistudent.dto.ApiResponse;
import com.flexistudent.servlet.BaseServlet;
import com.flexistudent.util.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.UUID;

/**
 * Filter protecting cookie-based state-changing requests against Cross-Site Request Forgery (CSRF).
 */
@WebFilter(filterName = "CsrfFilter", urlPatterns = {"/api/*"})
public class CsrfFilter implements Filter {

    public static final String CSRF_HEADER_NAME = "X-CSRF-Token";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String method = req.getMethod();
        String path = req.getRequestURI();

        // 1. Safe methods: issue/ensure token and attach to response header
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method) || "OPTIONS".equalsIgnoreCase(method)) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                String token = (String) session.getAttribute(BaseServlet.SESSION_CSRF_KEY);
                if (token == null) {
                    token = UUID.randomUUID().toString();
                    session.setAttribute(BaseServlet.SESSION_CSRF_KEY, token);
                }
                resp.setHeader(CSRF_HEADER_NAME, token);
            }
            chain.doFilter(request, response);
            return;
        }

        // 2. State-changing methods (POST, PUT, DELETE)
        // Login does not have an established session yet, so skip CSRF check
        if (path.endsWith("/api/auth/login")) {
            chain.doFilter(request, response);
            return;
        }

        // For other protected state-changing endpoints, validate token against session
        HttpSession session = req.getSession(false);
        if (session != null) {
            String expectedToken = (String) session.getAttribute(BaseServlet.SESSION_CSRF_KEY);
            String clientToken = req.getHeader(CSRF_HEADER_NAME);

            if (expectedToken == null || clientToken == null || !expectedToken.equals(clientToken.trim())) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                resp.setContentType("application/json");
                resp.setCharacterEncoding("UTF-8");
                resp.getWriter().write(JsonUtil.toJson(ApiResponse.error("CSRF token validation failed.")));
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
