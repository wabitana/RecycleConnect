package com.recycleconnect.controllers;

import com.recycleconnect.config.ServiceRegistry;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.UnauthorizedException;
import com.recycleconnect.filters.AuthenticationFilter;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;

public abstract class BaseServlet extends HttpServlet {
    @FunctionalInterface
    protected interface ServletAction {
        void execute() throws Exception;
    }

    protected void handle(HttpServletResponse resp, ServletAction action) throws IOException {
        try {
            action.execute();
        } catch (Throwable ex) {
            JsonUtil.writeError(resp, ex);
        }
    }

    protected ServiceRegistry registry(HttpServletRequest req) {
        return (ServiceRegistry) req.getServletContext().getAttribute(ServiceRegistry.CONTEXT_ATTR);
    }

    protected User currentUser(HttpServletRequest req) {
        Object attr = req.getAttribute(AuthenticationFilter.REQ_AUTH_USER);
        return attr instanceof User u ? u : null;
    }

    protected User requireAuth(HttpServletRequest req) {
        User u = currentUser(req);
        if (u == null) {
            throw new UnauthorizedException("Authentication required");
        }
        return u;
    }

    protected User requireRole(HttpServletRequest req, UserRole... allowedRoles) {
        User u = requireAuth(req);
        boolean allowed = Arrays.stream(allowedRoles).anyMatch(r -> r == u.getRole());
        if (!allowed) {
            throw new ForbiddenException("You do not have permission to perform this action");
        }
        return u;
    }

    protected long parseIdSegment(String segment, String name) {
        try {
            long id = Long.parseLong(segment);
            if (id <= 0) {
                throw new BadRequestException("Invalid " + name);
            }
            return id;
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid " + name + ": " + segment);
        }
    }

    protected int getIntParam(HttpServletRequest req, String name, int defaultValue) {
        String val = req.getParameter(name);
        if (val == null || val.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    protected Long getLongParam(HttpServletRequest req, String name) {
        String val = req.getParameter(name);
        if (val == null || val.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid numeric parameter: " + name);
        }
    }

    protected BigDecimal getDecimalParam(HttpServletRequest req, String name) {
        String val = req.getParameter(name);
        if (val == null || val.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(val.trim());
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid decimal parameter: " + name);
        }
    }

    protected String getClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
