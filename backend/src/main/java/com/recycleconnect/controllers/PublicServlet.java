package com.recycleconnect.controllers;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.filters.AuthenticationFilter;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import com.recycleconnect.validators.InputValidator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/public/*"})
public class PublicServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            switch (path) {
                case "/stats" -> JsonUtil.writeSuccess(resp, 200, "Platform statistics",
                        registry(req).getAdminService().getPublicStats());
                case "/announcements" -> JsonUtil.writeSuccess(resp, 200, "Active announcements",
                        registry(req).getAdminService().listAnnouncements(true));
                default -> throw new NotFoundException("Public endpoint not found");
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if ("/contact".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                Map<String, String> errors = new LinkedHashMap<>();
                String name = body.get("name");
                String email = body.get("email");
                String phone = body.get("phone");
                String category = body.getOrDefault("category", "GENERAL");
                String subject = body.get("subject");
                String message = body.get("message");

                InputValidator.requireNonBlank(errors, "name", name, "Your name", 150);
                InputValidator.validateEmail(errors, "email", email);
                InputValidator.requireNonBlank(errors, "subject", subject, "Subject", 200);
                InputValidator.requireNonBlank(errors, "message", message, "Message", 4000);
                InputValidator.throwIfHasErrors(errors);

                Object userAttr = req.getAttribute(AuthenticationFilter.REQ_AUTH_USER);
                Long uid = userAttr instanceof User u ? u.getId() : null;

                Map<String, Object> saved = registry(req).getContactAndEmailRepository().createContactMessage(
                        name.trim(),
                        email.trim().toLowerCase(),
                        InputValidator.clean(phone),
                        subject.trim(),
                        category != null && !category.isBlank() ? category.trim().toUpperCase() : "GENERAL",
                        message.trim(),
                        uid
                );
                long inquiryId = ((Number) saved.get("id")).longValue();
                registry(req).getEmailService().sendContactFormEmails(
                        inquiryId,
                        name.trim(),
                        email.trim().toLowerCase(),
                        InputValidator.clean(phone),
                        category != null ? category.trim() : "GENERAL",
                        subject.trim(),
                        message.trim()
                );
                JsonUtil.writeSuccess(resp, 201,
                        "Your message has been received and forwarded to our support email. A confirmation copy was sent to your inbox.",
                        saved);
                return;
            }
            throw new NotFoundException("Public endpoint not found");
        });
    }
}
