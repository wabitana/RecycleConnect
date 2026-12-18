package com.recycleconnect.controllers;

import com.recycleconnect.dto.LoginRequest;
import com.recycleconnect.dto.RegisterRequest;
import com.recycleconnect.dto.UserDto;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.filters.AuthenticationFilter;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.CsrfUtil;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/auth/*"})
public class AuthServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            boolean secureCookie = registry(req).getAppConfig().isSessionCookieSecure();
            switch (path) {
                case "/me" -> {
                    User current = requireAuth(req);
                    UserDto dto = registry(req).getAuthService().getCurrentUser(current.getId());
                    HttpSession session = req.getSession(true);
                    String csrf = CsrfUtil.getOrCreateToken(session);
                    CsrfUtil.writeCsrfCookie(resp, csrf, secureCookie);
                    dto.setCsrfToken(csrf);
                    JsonUtil.writeSuccess(resp, 200, "Authenticated user", dto);
                }
                case "/csrf" -> {
                    HttpSession session = req.getSession(true);
                    String csrf = CsrfUtil.getOrCreateToken(session);
                    CsrfUtil.writeCsrfCookie(resp, csrf, secureCookie);
                    JsonUtil.writeSuccess(resp, 200, "CSRF token issued", Map.of("csrfToken", csrf));
                }
                default -> throw new NotFoundException("Auth endpoint not found");
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            boolean secureCookie = registry(req).getAppConfig().isSessionCookieSecure();

            switch (path) {
                case "/register" -> {
                    RegisterRequest body = JsonUtil.readBody(req, RegisterRequest.class);
                    UserDto created = registry(req).getAuthService().register(body, getClientIp(req));
                    establishAuthenticatedSession(req, resp, created, secureCookie);
                    JsonUtil.writeSuccess(resp, 201, "Account registered successfully", created);
                }
                case "/login" -> {
                    LoginRequest body = JsonUtil.readBody(req, LoginRequest.class);
                    UserDto loggedIn = registry(req).getAuthService().login(body, getClientIp(req));
                    if (loggedIn.isTwoFactorRequired()) {
                        JsonUtil.writeSuccess(resp, 200, "Two-factor verification code sent to your email", loggedIn);
                    } else {
                        establishAuthenticatedSession(req, resp, loggedIn, secureCookie);
                        JsonUtil.writeSuccess(resp, 200, "Logged in successfully", loggedIn);
                    }
                }
                case "/verify-2fa" -> {
                    @SuppressWarnings("unchecked")
                    Map<String, String> body = JsonUtil.readBody(req, Map.class);
                    UserDto verified = registry(req).getAuthService()
                            .verifyTwoFactor(body.get("challengeToken"), body.get("code"), getClientIp(req));
                    establishAuthenticatedSession(req, resp, verified, secureCookie);
                    JsonUtil.writeSuccess(resp, 200, "Two-factor authentication verified", verified);
                }
                case "/verify-email" -> {
                    @SuppressWarnings("unchecked")
                    Map<String, String> body = JsonUtil.readBody(req, Map.class);
                    UserDto updated = registry(req).getAuthService()
                            .verifyEmail(body.get("token"), body.get("email"), body.get("code"), getClientIp(req));
                    JsonUtil.writeSuccess(resp, 200, "Email verified successfully", updated);
                }
                case "/resend-verification" -> {
                    @SuppressWarnings("unchecked")
                    Map<String, String> body = JsonUtil.readBody(req, Map.class);
                    HttpSession s = req.getSession(false);
                    Long uid = (s != null && s.getAttribute(AuthenticationFilter.SESSION_USER_ID) instanceof Long l) ? l : null;
                    registry(req).getAuthService().resendVerification(uid, body != null ? body.get("email") : null);
                    JsonUtil.writeSuccess(resp, 200, "If the account needs verification, a new verification email has been sent.", Map.of("sent", true));
                }
                case "/logout" -> {
                    HttpSession session = req.getSession(false);
                    if (session != null) {
                        session.invalidate();
                    }
                    CsrfUtil.writeCsrfCookie(resp, "", secureCookie);
                    JsonUtil.writeSuccess(resp, 200, "Logged out successfully", null);
                }
                case "/forgot-password" -> {
                    @SuppressWarnings("unchecked")
                    Map<String, String> body = JsonUtil.readBody(req, Map.class);
                    String devToken = registry(req).getAuthService().initiatePasswordReset(body.get("email"));
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("sent", true);
                    if (devToken != null) {
                        result.put("devResetToken", devToken);
                    }
                    JsonUtil.writeSuccess(resp, 200,
                            "If an account with that email exists, password reset instructions have been sent.", result);
                }
                case "/reset-password" -> {
                    @SuppressWarnings("unchecked")
                    Map<String, String> body = JsonUtil.readBody(req, Map.class);
                    registry(req).getAuthService().resetPassword(body.get("token"), body.get("newPassword"));
                    JsonUtil.writeSuccess(resp, 200, "Password has been reset successfully", null);
                }
                default -> throw new NotFoundException("Auth endpoint not found");
            }
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User current = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            @SuppressWarnings("unchecked")
            Map<String, Object> body = JsonUtil.readBody(req, Map.class);
            switch (path) {
                case "/2fa" -> {
                    boolean enabled = body.get("enabled") instanceof Boolean b && b;
                    UserDto updated = registry(req).getAuthService().toggleTwoFactor(current.getId(), enabled, getClientIp(req));
                    JsonUtil.writeSuccess(resp, 200,
                            enabled ? "Email 2FA enabled" : "Email 2FA disabled", updated);
                }
                case "/email-preferences" -> {
                    boolean enabled = !(body.get("emailNotificationsEnabled") instanceof Boolean b) || b;
                    UserDto updated = registry(req).getAuthService().updateEmailPreferences(current.getId(), enabled);
                    JsonUtil.writeSuccess(resp, 200, "Email notification preferences updated", updated);
                }
                default -> throw new NotFoundException("Auth endpoint not found");
            }
        });
    }

    private void establishAuthenticatedSession(HttpServletRequest req, HttpServletResponse resp, UserDto user, boolean secureCookie) {
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(AuthenticationFilter.SESSION_USER_ID, user.getId());
        String csrf = CsrfUtil.rotateToken(session);
        CsrfUtil.writeCsrfCookie(resp, csrf, secureCookie);
        user.setCsrfToken(csrf);
    }
}
