package com.flexistudent.servlet;

import com.flexistudent.dto.ApiResponse;
import com.flexistudent.dto.UserDto;
import com.flexistudent.filter.AuthFilter;
import com.flexistudent.filter.CorsFilter;
import com.flexistudent.filter.CsrfFilter;
import com.flexistudent.model.User;
import com.flexistudent.service.AuthService;
import com.flexistudent.service.StudentService;
import com.flexistudent.util.DBConnection;
import com.flexistudent.util.JsonUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.*;

/**
 * Full runtime verification test testing live MySQL, AuthFilter, CsrfFilter,
 * CorsFilter, HealthServlet, and AuthServlet end-to-end.
 */
public class ServletRuntimeVerificationTest {

    private static AuthService authService;
    private static StudentService studentService;

    @BeforeAll
    public static void setup() {
        assumeTrue(DBConnection.isConnectionValid(3), "Skipping test if live MySQL is unreachable");
        authService = new AuthService();
        studentService = new StudentService();
    }

    @Test
    @DisplayName("1. Runtime check: /api/health verifies MySQL live connection")
    public void testLiveHealthCheck() throws Exception {
        HealthServlet healthServlet = new HealthServlet();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);

        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));

        healthServlet.doGet(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_OK);
        String output = sw.toString();
        assertTrue(output.contains("\"status\":\"UP\""));
        assertTrue(output.contains("\"database\":\"CONNECTED\""));
    }

    @Test
    @DisplayName("2. Runtime check: Login with demo credentials, session creation, and CSRF token")
    public void testLiveLoginAndSessionLifecycle() throws Exception {
        AuthServlet authServlet = new AuthServlet(authService);
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getPathInfo()).thenReturn("/login");
        String credentialsJson = "{\"username\":\"admin\",\"password\":\"admin123\"}";
        when(req.getReader()).thenReturn(new BufferedReader(new StringReader(credentialsJson)));
        when(req.getRemoteAddr()).thenReturn("127.0.0.1");
        when(req.getSession(false)).thenReturn(null);
        when(req.getSession(true)).thenReturn(session);

        Map<String, Object> sessionAttributes = new HashMap<>();
        doAnswer(inv -> {
            sessionAttributes.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(session).setAttribute(anyString(), any());

        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));

        authServlet.doPost(req, resp);

        verify(resp).setStatus(HttpServletResponse.SC_OK);
        String json = sw.toString();
        assertTrue(json.contains("Login successful"));
        assertTrue(json.contains("\"username\":\"admin\""));
        assertTrue(json.contains("\"role\":\"ADMIN\""));
        assertFalse(json.contains("passwordHash"));

        // Verify session attributes
        assertNotNull(sessionAttributes.get(BaseServlet.SESSION_USER_KEY));
        assertNotNull(sessionAttributes.get(BaseServlet.SESSION_CSRF_KEY));
        String csrfToken = (String) sessionAttributes.get(BaseServlet.SESSION_CSRF_KEY);
        verify(resp).setHeader("X-CSRF-Token", csrfToken);
    }

    @Test
    @DisplayName("3. Runtime check: Protected endpoint without session rejected with 401")
    public void testProtectedEndpointWithoutSession() throws Exception {
        AuthFilter authFilter = new AuthFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getMethod()).thenReturn("GET");
        when(req.getRequestURI()).thenReturn("/flexistudent/api/students/profile");
        when(req.getSession(false)).thenReturn(null);

        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));

        authFilter.doFilter(req, resp, chain);

        verify(resp).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verify(chain, never()).doFilter(req, resp);
        assertTrue(sw.toString().contains("Unauthorized"));
    }

    @Test
    @DisplayName("4. Runtime check: CSRF protection blocks state-changing request without valid token")
    public void testCsrfBlocksStateChangeWithoutToken() throws Exception {
        CsrfFilter csrfFilter = new CsrfFilter();
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getMethod()).thenReturn("POST");
        when(req.getRequestURI()).thenReturn("/flexistudent/api/submissions");
        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_CSRF_KEY)).thenReturn("valid-session-csrf-1234");
        when(req.getHeader(CsrfFilter.CSRF_HEADER_NAME)).thenReturn(null); // Missing header

        StringWriter sw = new StringWriter();
        when(resp.getWriter()).thenReturn(new PrintWriter(sw));

        csrfFilter.doFilter(req, resp, chain);

        verify(resp).setStatus(HttpServletResponse.SC_FORBIDDEN);
        verify(chain, never()).doFilter(req, resp);
        assertTrue(sw.toString().contains("CSRF"));
    }

    @Test
    @DisplayName("5. Runtime check: CORS filter allows localhost origin from allowlist and sets credentials header")
    public void testCorsHeadersForViteFrontend() throws Exception {
        CorsFilter corsFilter = new CorsFilter();
        // Must call init() to populate the allowedOrigins set (mirrors container lifecycle)
        corsFilter.init(mock(jakarta.servlet.FilterConfig.class));

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getMethod()).thenReturn("GET");
        when(req.getHeader("Origin")).thenReturn("http://localhost:5173");

        corsFilter.doFilter(req, resp, chain);

        verify(resp).setHeader("Access-Control-Allow-Origin", "http://localhost:5173");
        verify(resp).setHeader("Access-Control-Allow-Credentials", "true");
        verify(chain).doFilter(req, resp);
    }
}
