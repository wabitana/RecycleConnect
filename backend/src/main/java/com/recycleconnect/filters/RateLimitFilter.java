package com.recycleconnect.filters;

import com.recycleconnect.dto.ApiResponse;
import com.recycleconnect.utils.JsonUtil;
import com.recycleconnect.utils.RateLimiter;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class RateLimitFilter implements Filter {
    private final RateLimiter authLimiter = new RateLimiter(20, 60);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI();
        if ("POST".equalsIgnoreCase(req.getMethod()) && (
                path.endsWith("/api/auth/login") ||
                path.endsWith("/api/auth/register") ||
                path.endsWith("/api/auth/forgot-password") ||
                path.endsWith("/api/auth/reset-password"))) {
            String key = extractClientIp(req) + ":" + path;
            if (!authLimiter.allow(key)) {
                JsonUtil.writeJson(resp, 429, ApiResponse.error("Too many requests. Please wait a minute before trying again."));
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private String extractClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
