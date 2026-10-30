package com.flexistudent.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.io.IOException;
import java.util.Collection;

/**
 * Servlet filter that appends {@code SameSite=None} to every {@code Set-Cookie}
 * header emitted by downstream filters and servlets.
 * <p>
 * This is necessary because the Jakarta Servlet 6.0 {@code <cookie-config>} element
 * does not support the {@code SameSite} attribute. When the Vite frontend (Vercel)
 * and Java backend (Railway) are on different origins, browsers require
 * {@code SameSite=None; Secure} to send session cookies cross-origin.
 * <p>
 * This filter MUST run before the CORS filter in the filter chain (declared first
 * in {@code web.xml}) so that Set-Cookie headers produced later are intercepted.
 */
@WebFilter(filterName = "SameSiteCookieFilter", urlPatterns = {"/*"})
public class SameSiteCookieFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // Wrap response to intercept Set-Cookie headers after the chain completes
        HttpServletResponseWrapper wrappedResponse = new HttpServletResponseWrapper(httpResponse) {
            @Override
            public void addHeader(String name, String value) {
                if ("Set-Cookie".equalsIgnoreCase(name) && value != null) {
                    super.addHeader(name, appendSameSite(value));
                } else {
                    super.addHeader(name, value);
                }
            }

            @Override
            public void setHeader(String name, String value) {
                if ("Set-Cookie".equalsIgnoreCase(name) && value != null) {
                    super.setHeader(name, appendSameSite(value));
                } else {
                    super.setHeader(name, value);
                }
            }
        };

        chain.doFilter(request, wrappedResponse);

        // Also patch any Set-Cookie headers set by the container after doFilter (if response not yet committed)
        if (!httpResponse.isCommitted()) {
            Collection<String> cookieHeaders = httpResponse.getHeaders("Set-Cookie");
            if (cookieHeaders != null && !cookieHeaders.isEmpty()) {
                boolean first = true;
                for (String header : cookieHeaders) {
                    String patched = appendSameSite(header);
                    if (first) {
                        httpResponse.setHeader("Set-Cookie", patched);
                        first = false;
                    } else {
                        httpResponse.addHeader("Set-Cookie", patched);
                    }
                }
            }
        }
    }

    /**
     * Appends {@code ; SameSite=None} to a Set-Cookie header value if not already present.
     */
    private static String appendSameSite(String cookieValue) {
        if (cookieValue == null) return null;
        // If already has SameSite directive, leave as-is
        if (cookieValue.toLowerCase().contains("samesite")) {
            return cookieValue;
        }
        return cookieValue + "; SameSite=None";
    }
}
