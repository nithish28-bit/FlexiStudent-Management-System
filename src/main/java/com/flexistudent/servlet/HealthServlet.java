package com.flexistudent.servlet;

import com.flexistudent.util.DBConnection;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Public health check servlet verifying application status and MySQL connectivity.
 */
@WebServlet(name = "HealthServlet", urlPatterns = {"/api/health"})
public class HealthServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        boolean dbHealthy = DBConnection.isConnectionValid(3);

        Map<String, Object> health = new HashMap<>();
        health.put("status", dbHealthy ? "UP" : "DEGRADED");
        health.put("database", dbHealthy ? "CONNECTED" : "DISCONNECTED");
        health.put("service", "FlexiStudent Backend");
        health.put("version", "1.0.0");
        health.put("timestamp", LocalDateTime.now());

        if (dbHealthy) {
            sendSuccess(resp, "Service is healthy", health);
        } else {
            sendJsonResponse(resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    com.flexistudent.dto.ApiResponse.ok("Database unavailable", health));
        }
    }
}
