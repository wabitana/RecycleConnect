package com.recycleconnect.filters;

import com.recycleconnect.dto.ApiResponse;
import com.recycleconnect.utils.CsrfUtil;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Set;

public class CsrfFilter implements Filter {
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final Set<String> CSRF_EXEMPT_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/forgot-password",
            "/api/auth/reset-password"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if (SAFE_METHODS.contains(req.getMethod().toUpperCase())) {
            chain.doFilter(request, response);
            return;
        }

        String path = normalizePath(req);
        if (CSRF_EXEMPT_PATHS.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Enforce CSRF validation when session is authenticated
        if (req.getAttribute(AuthenticationFilter.REQ_AUTH_USER) != null && !CsrfUtil.isValid(req)) {
            JsonUtil.writeJson(resp, 403, ApiResponse.error("Invalid or missing CSRF token"));
            return;
        }

        chain.doFilter(request, response);
    }

    private String normalizePath(HttpServletRequest req) {
        String ctx = req.getContextPath();
        String uri = req.getRequestURI();
        return (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
    }
}
