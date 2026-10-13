package com.flexistudent.servlet;

import com.flexistudent.dto.UserDto;
import com.flexistudent.exception.AuthenticationException;
import com.flexistudent.model.Admin;
import com.flexistudent.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServletTest {

    @Mock
    private AuthService authService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession session;

    private AuthServlet authServlet;
    private StringWriter responseWriter;

    @BeforeEach
    public void setup() throws Exception {
        authServlet = new AuthServlet(authService);
        responseWriter = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(responseWriter));
    }

    @Test
    @DisplayName("Login success: rotates session, attaches CSRF token, and returns UserDto")
    public void testLoginSuccess() throws Exception {
        when(request.getPathInfo()).thenReturn("/login");

        String jsonBody = "{\"username\":\"admin\",\"password\":\"admin123\"}";
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(jsonBody)));
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        UserDto userDto = new UserDto();
        userDto.setUserId(1);
        userDto.setUsername("admin");
        userDto.setRole("ADMIN");

        Admin adminEntity = new Admin(1, "admin", "secret_hash", "admin@college.edu");
        when(authService.authenticate(eq("admin"), eq("admin123"), anyString())).thenReturn(userDto);
        when(authService.getUserEntity(1)).thenReturn(adminEntity);

        when(request.getSession(false)).thenReturn(null);
        when(request.getSession(true)).thenReturn(session);

        authServlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        verify(session).setAttribute(eq(BaseServlet.SESSION_USER_KEY), eq(adminEntity));
        verify(session).setAttribute(eq(BaseServlet.SESSION_CSRF_KEY), anyString());
        verify(response).setHeader(eq("X-CSRF-Token"), anyString());

        String json = responseWriter.toString();
        assertTrue(json.contains("Login successful"));
        assertTrue(json.contains("admin"));
        assertFalse(json.contains("secret_hash"), "Password hash must not appear in response");
    }

    @Test
    @DisplayName("Login failure: returns 401 Unauthorized with error message")
    public void testLoginFailure() throws Exception {
        when(request.getPathInfo()).thenReturn("/login");
        String jsonBody = "{\"username\":\"admin\",\"password\":\"wrong\"}";
        when(request.getReader()).thenReturn(new BufferedReader(new StringReader(jsonBody)));
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        when(authService.authenticate(anyString(), anyString(), anyString()))
                .thenThrow(new AuthenticationException("Invalid username/email or password."));

        authServlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        String json = responseWriter.toString();
        assertTrue(json.contains("Invalid username/email or password."));
    }

    @Test
    @DisplayName("Logout: invalidates active session and returns 200")
    public void testLogout() throws Exception {
        when(request.getPathInfo()).thenReturn("/logout");
        when(request.getSession(false)).thenReturn(session);

        authServlet.doPost(request, response);

        verify(session).invalidate();
        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(responseWriter.toString().contains("Logged out successfully"));
    }

    @Test
    @DisplayName("Get current user (/me): returns 200 with UserDto if authenticated")
    public void testGetMeAuthenticated() throws Exception {
        when(request.getPathInfo()).thenReturn("/me");
        when(request.getSession(false)).thenReturn(session);

        Admin adminEntity = new Admin(1, "admin", "hash", "admin@college.edu");
        when(session.getAttribute(BaseServlet.SESSION_USER_KEY)).thenReturn(adminEntity);

        UserDto userDto = new UserDto();
        userDto.setUserId(1);
        userDto.setUsername("admin");
        when(authService.getCurrentUserDto(1)).thenReturn(userDto);

        authServlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(responseWriter.toString().contains("admin"));
    }
}
