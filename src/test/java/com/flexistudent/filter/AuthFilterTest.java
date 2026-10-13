package com.flexistudent.filter;

import com.flexistudent.model.Admin;
import com.flexistudent.servlet.BaseServlet;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthFilterTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private HttpSession session;

    private AuthFilter authFilter;

    @BeforeEach
    public void setup() {
        authFilter = new AuthFilter();
    }

    @Test
    @DisplayName("Whitelisted public endpoint (/api/auth/login) bypasses authentication")
    public void testWhitelistedLoginEndpointAllowed() throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getRequestURI()).thenReturn("/flexistudent/api/auth/login");

        authFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }

    @Test
    @DisplayName("Preflight OPTIONS request bypasses authentication")
    public void testOptionsRequestAllowed() throws Exception {
        when(request.getMethod()).thenReturn("OPTIONS");

        authFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Protected endpoint without active session returns 401 Unauthorized")
    public void testProtectedEndpointWithoutSessionRejected() throws Exception {
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn("/flexistudent/api/students/profile");
        when(request.getSession(false)).thenReturn(null);

        StringWriter out = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(out));

        authFilter.doFilter(request, response, filterChain);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        verify(filterChain, never()).doFilter(request, response);
        assertTrue(out.toString().contains("Unauthorized"));
    }

    @Test
    @DisplayName("Protected endpoint with valid session proceeds along filter chain")
    public void testProtectedEndpointWithSessionAllowed() throws Exception {
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn("/flexistudent/api/students/profile");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(new Admin(1, "admin", "hash", "a@c.edu"));

        authFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    }
}
