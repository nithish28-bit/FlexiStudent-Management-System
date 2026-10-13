package com.flexistudent.filter;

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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CsrfFilterTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private HttpSession session;

    private CsrfFilter csrfFilter;

    @BeforeEach
    public void setup() {
        csrfFilter = new CsrfFilter();
    }

    @Test
    @DisplayName("Safe GET request attaches CSRF token to response header")
    public void testGetRequestAttachesCsrfToken() throws Exception {
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn("/flexistudent/api/students/profile");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_CSRF_KEY)).thenReturn("valid-token-123");

        csrfFilter.doFilter(request, response, filterChain);

        verify(response).setHeader(eq(CsrfFilter.CSRF_HEADER_NAME), eq("valid-token-123"));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("POST to login endpoint skips CSRF validation")
    public void testLoginEndpointSkipsCsrf() throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getRequestURI()).thenReturn("/flexistudent/api/auth/login");

        csrfFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    @DisplayName("State-changing POST with matching X-CSRF-Token proceeds")
    public void testPostWithValidTokenAllowed() throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getRequestURI()).thenReturn("/flexistudent/api/submissions");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_CSRF_KEY)).thenReturn("token-abc-999");
        when(request.getHeader(CsrfFilter.CSRF_HEADER_NAME)).thenReturn("token-abc-999");

        csrfFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    @DisplayName("State-changing POST with missing or mismatched X-CSRF-Token is blocked with 403 Forbidden")
    public void testPostWithInvalidTokenBlocked() throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getRequestURI()).thenReturn("/flexistudent/api/submissions");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(BaseServlet.SESSION_CSRF_KEY)).thenReturn("token-abc-999");
        when(request.getHeader(CsrfFilter.CSRF_HEADER_NAME)).thenReturn("WRONG-TOKEN");

        StringWriter out = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(out));

        csrfFilter.doFilter(request, response, filterChain);

        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        verify(filterChain, never()).doFilter(request, response);
        assertTrue(out.toString().contains("CSRF"));
    }
}
