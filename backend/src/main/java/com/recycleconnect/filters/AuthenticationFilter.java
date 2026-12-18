package com.recycleconnect.filters;

import com.recycleconnect.config.ServiceRegistry;
import com.recycleconnect.dto.ApiResponse;
import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

public class AuthenticationFilter implements Filter {
    public static final String SESSION_USER_ID = "RC_USER_ID";
    public static final String REQ_AUTH_USER = "RC_AUTH_USER";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        ServiceRegistry registry = (ServiceRegistry) req.getServletContext().getAttribute(ServiceRegistry.CONTEXT_ATTR);
        HttpSession session = req.getSession(false);

        User currentUser = null;
        if (session != null && registry != null) {
            Object uidObj = session.getAttribute(SESSION_USER_ID);
            if (uidObj instanceof Long uid) {
                Optional<User> opt = registry.getUserRepository().findById(uid);
                if (opt.isPresent()) {
                    currentUser = opt.get();
                    if (currentUser.getAccountStatus() == AccountStatus.SUSPENDED) {
                        session.invalidate();
                        JsonUtil.writeJson(resp, 403, ApiResponse.error("Your account has been suspended"));
                        return;
                    }
                    req.setAttribute(REQ_AUTH_USER, currentUser);
                } else {
                    session.invalidate();
                }
            }
        }

        String path = normalizePath(req);
        if (isPublicEndpoint(req.getMethod(), path)) {
            chain.doFilter(request, response);
            return;
        }

        if (currentUser == null) {
            JsonUtil.writeJson(resp, 401, ApiResponse.error("Authentication required"));
            return;
        }

        if (path.startsWith("/api/admin") && currentUser.getRole() != UserRole.ADMIN) {
            JsonUtil.writeJson(resp, 403, ApiResponse.error("Administrator privileges required"));
            return;
        }

        chain.doFilter(request, response);
    }

    private String normalizePath(HttpServletRequest req) {
        String ctx = req.getContextPath();
        String uri = req.getRequestURI();
        return (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
    }

    private boolean isPublicEndpoint(String method, String path) {
        if (path.startsWith("/api/health")
                || path.equals("/api/auth/register")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/verify-2fa")
                || path.equals("/api/auth/verify-email")
                || path.equals("/api/auth/resend-verification")
                || path.equals("/api/auth/logout")
                || path.equals("/api/auth/forgot-password")
                || path.equals("/api/auth/reset-password")
                || path.equals("/api/auth/csrf")
                || path.equals("/api/public/stats")
                || path.equals("/api/public/announcements")
                || path.equals("/api/public/contact")) {
            return true;
        }
        if ("GET".equalsIgnoreCase(method)) {
            if (path.equals("/api/materials")
                    || path.equals("/api/materials/categories")
                    || path.matches("^/api/materials/\\d+$")
                    || path.startsWith("/api/files/materials/")
                    || path.matches("^/api/users/\\d+$")
                    || path.equals("/api/ecosystem/benchmarks")
                    || path.equals("/api/ecosystem/wanted")
                    || path.equals("/api/ecosystem/leaderboard")
                    || path.matches("^/api/ecosystem/passports/\\d+$")
                    || path.matches("^/api/ecosystem/users/\\d+/reviews$")) {
                return true;
            }
        }
        return false;
    }
}
