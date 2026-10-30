package com.flexistudent.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Filter handling Cross-Origin Resource Sharing (CORS).
 * <p>
 * Allowed origins are determined by:
 * <ol>
 * <li>The {@code CORS_ALLOWED_ORIGINS} environment variable (comma-separated
 * list,
 * e.g. {@code https://flexistudent.vercel.app,https://custom.domain.com})</li>
 * <li>Common localhost development origins (always permitted)</li>
 * </ol>
 * Only origins on the allowlist receive {@code Access-Control-Allow-Origin}
 * with {@code credentials: true}. Arbitrary origins are never reflected.
 */
@WebFilter(filterName = "CorsFilter", urlPatterns = { "/api/*" })
public class CorsFilter implements Filter {

    private static final Logger LOGGER = LoggerFactory.getLogger(CorsFilter.class);
    private final Set<String> allowedOrigins = new LinkedHashSet<>();

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Always allow common localhost dev origins
        allowedOrigins.add("http://localhost:3000");
        allowedOrigins.add("http://localhost:5173");
        allowedOrigins.add("http://127.0.0.1:3000");
        allowedOrigins.add("http://127.0.0.1:5173");
        allowedOrigins.add("http://0.0.0.0:3000");

        // Production / staging origins from environment variable
        String envOrigins = System.getenv("CORS_ALLOWED_ORIGINS");
        if (envOrigins != null && !envOrigins.isBlank()) {
            for (String o : envOrigins.split(",")) {
                String trimmed = o.trim();
                // Remove trailing slash if present
                if (trimmed.endsWith("/")) {
                    trimmed = trimmed.substring(0, trimmed.length() - 1);
                }
                if (!trimmed.isEmpty()) {
                    allowedOrigins.add(trimmed);
                }
            }
        }
        LOGGER.info("CORS allowlist: {}", allowedOrigins);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String origin = req.getHeader("Origin");
        if (origin != null && allowedOrigins.contains(origin)) {
            resp.setHeader("Access-Control-Allow-Origin", origin);
            resp.setHeader("Access-Control-Allow-Credentials", "true");
            resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS, HEAD");
            resp.setHeader("Access-Control-Allow-Headers",
                    "Origin, Content-Type, Accept, Authorization, X-CSRF-Token, X-Requested-With");
            resp.setHeader("Access-Control-Expose-Headers", "X-CSRF-Token");
            resp.setHeader("Access-Control-Max-Age", "3600");
        }

        // Handle preflight OPTIONS request immediately
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            resp.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        chain.doFilter(request, response);
    }
}