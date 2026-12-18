package com.recycleconnect.controllers;

import com.recycleconnect.dto.MaterialFilter;
import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.MaterialAvailability;
import com.recycleconnect.enums.ReportStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import com.recycleconnect.validators.InputValidator;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/*"})
public class AdminServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            requireRole(req, UserRole.ADMIN);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            int page = getIntParam(req, "page", 1);
            int pageSize = getIntParam(req, "pageSize", 20);
            var adminService = registry(req).getAdminService();

            switch (path) {
                case "/dashboard" -> JsonUtil.writeSuccess(resp, 200, "Admin dashboard statistics",
                        adminService.getDashboardStats());
                case "/users" -> {
                    String evParam = req.getParameter("emailVerified");
                    Boolean emailVerified = (evParam != null && !evParam.isBlank()) ? Boolean.parseBoolean(evParam) : null;
                    JsonUtil.writeSuccess(resp, 200, "Users list",
                            adminService.listUsers(req.getParameter("search"), req.getParameter("role"),
                                    req.getParameter("status"), emailVerified, req.getParameter("sortBy"), page, pageSize));
                }
                case "/users/counts" -> JsonUtil.writeSuccess(resp, 200, "User directory counts",
                        adminService.getUserDirectoryCounts());
                case "/companies" -> JsonUtil.writeSuccess(resp, 200, "Companies list",
                        adminService.listCompanies(req.getParameter("search"), req.getParameter("status"), page, pageSize));
                case "/materials" -> {
                    MaterialFilter filter = new MaterialFilter();
                    filter.setSearch(req.getParameter("search"));
                    filter.setCategoryId(getLongParam(req, "categoryId"));
                    filter.setCity(req.getParameter("city"));
                    filter.setAvailabilityStatus(req.getParameter("status"));
                    filter.setPage(page);
                    filter.setPageSize(pageSize);
                    JsonUtil.writeSuccess(resp, 200, "Materials moderation list", adminService.listAllMaterials(filter));
                }
                case "/requests" -> JsonUtil.writeSuccess(resp, 200, "Requests monitoring list",
                        adminService.listAllRequests(req.getParameter("status"), req.getParameter("search"), page, pageSize));
                case "/reports" -> JsonUtil.writeSuccess(resp, 200, "Reports list",
                        adminService.listReports(req.getParameter("status"), page, pageSize));
                case "/audit-logs" -> JsonUtil.writeSuccess(resp, 200, "Audit logs",
                        adminService.listAuditLogs(req.getParameter("action"), page, pageSize));
                case "/settings" -> JsonUtil.writeSuccess(resp, 200, "System settings", adminService.getSettings());
                case "/announcements" -> JsonUtil.writeSuccess(resp, 200, "Announcements", adminService.listAnnouncements(false));
                case "/manifests" -> JsonUtil.writeSuccess(resp, 200, "All digital manifests", registry(req).getEcosystemService().adminListManifests());
                case "/reviews" -> JsonUtil.writeSuccess(resp, 200, "All reviews", registry(req).getEcosystemService().adminListReviews());
                case "/support-tickets" -> JsonUtil.writeSuccess(resp, 200, "All support tickets", registry(req).getEcosystemService().adminListTickets());
                case "/impact-certificates" -> JsonUtil.writeSuccess(resp, 200, "All ESG certificates", registry(req).getEcosystemService().adminListCertificates());
                case "/webhooks" -> JsonUtil.writeSuccess(resp, 200, "All webhooks", registry(req).getEcosystemService().adminListWebhooks());
                case "/schedules" -> JsonUtil.writeSuccess(resp, 200, "All pickup schedules", registry(req).getEcosystemService().adminListSchedules());
                case "/contact-messages" -> JsonUtil.writeSuccess(resp, 200, "Contact inquiries",
                        registry(req).getContactAndEmailRepository().listContactMessages());
                case "/email-logs" -> JsonUtil.writeSuccess(resp, 200, "Email delivery logs",
                        registry(req).getContactAndEmailRepository().listEmailLogs(100));
                default -> {
                    if (path.matches("^/users/\\d+$")) {
                        long userId = parseIdSegment(path.split("/")[2], "user ID");
                        JsonUtil.writeSuccess(resp, 200, "User profile & activity summary", adminService.getUserFullDetails(userId));
                        return;
                    }
                    throw new NotFoundException("Admin endpoint not found");
                }
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User admin = requireRole(req, UserRole.ADMIN);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            var adminService = registry(req).getAdminService();

            if ("/users".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "User created",
                        adminService.createUserByAdmin(body, admin, getClientIp(req)));
                return;
            }
            if ("/users/bulk-action".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                java.util.List<Long> ids = new java.util.ArrayList<>();
                if (body.get("userIds") instanceof java.util.List<?> rawList) {
                    for (Object o : rawList) {
                        if (o instanceof Number n) ids.add(n.longValue());
                    }
                }
                String action = body.get("action") != null ? body.get("action").toString() : "";
                JsonUtil.writeSuccess(resp, 200, "Bulk action completed",
                        adminService.bulkUserAction(ids, action, admin, getClientIp(req)));
                return;
            }
            if (path.matches("^/users/\\d+/message-email$")) {
                long userId = parseIdSegment(path.split("/")[2], "user ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                adminService.adminSendDirectEmailToUser(userId, body.get("subject"), body.get("message"), admin, getClientIp(req));
                JsonUtil.writeSuccess(resp, 200, "Direct email & notification sent to user", null);
                return;
            }
            if ("/categories".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                var created = adminService.createCategory(body.get("name"), body.get("description"), body.get("iconName"), admin, getClientIp(req));
                JsonUtil.writeSuccess(resp, 201, "Category created", created);
                return;
            }
            if ("/announcements".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                var created = adminService.createAnnouncement(body.get("title"), body.get("content"), body.get("audience"), admin, getClientIp(req));
                JsonUtil.writeSuccess(resp, 201, "Announcement published", created);
                return;
            }
            if ("/benchmarks".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 200, "Price benchmark updated",
                        registry(req).getEcosystemService().upsertBenchmark(admin, body, getClientIp(req)));
                return;
            }
            if ("/test-email".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                String toEmail = body != null && body.get("toEmail") != null && !body.get("toEmail").isBlank()
                        ? body.get("toEmail").trim() : registry(req).getAppConfig().getSupportInboxEmail();
                String subject = body != null && body.get("subject") != null && !body.get("subject").isBlank()
                        ? body.get("subject").trim() : "RecycleConnect Live SMTP Test";
                String message = body != null && body.get("message") != null && !body.get("message").isBlank()
                        ? body.get("message").trim() : "SMTP email delivery from RecycleConnect Ethiopia is operational.";
                String deliveryStatus = registry(req).getEmailService().sendDirectTestEmail(toEmail, subject, message);
                registry(req).getAuditLogRepository().log(admin.getId(), admin.getEmail(), "TEST_EMAIL_SENT",
                        "EMAIL", null, "Sent test email to " + toEmail + " (" + deliveryStatus + ")", getClientIp(req));
                JsonUtil.writeSuccess(resp, 200, "Email dispatch result: " + deliveryStatus,
                        Map.of("status", deliveryStatus, "recipient", toEmail));
                return;
            }
            throw new NotFoundException("Admin endpoint not found");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User admin = requireRole(req, UserRole.ADMIN);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            var adminService = registry(req).getAdminService();
            String ip = getClientIp(req);

            if (path.matches("^/users/\\d+$")) {
                long userId = parseIdSegment(path.split("/")[2], "user ID");
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 200, "User updated", adminService.updateUserByAdmin(userId, body, admin, ip));
                return;
            }

            if (path.matches("^/users/\\d+/verify-email$")) {
                long userId = parseIdSegment(path.split("/")[2], "user ID");
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                boolean verified = !(body.get("verified") instanceof Boolean b) || b;
                JsonUtil.writeSuccess(resp, 200, "Email verification updated",
                        adminService.adminSetEmailVerified(userId, verified, admin, ip));
                return;
            }

            if (path.matches("^/users/\\d+/2fa$")) {
                long userId = parseIdSegment(path.split("/")[2], "user ID");
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                boolean enabled = body.get("enabled") instanceof Boolean b && b;
                JsonUtil.writeSuccess(resp, 200, "User 2FA updated",
                        adminService.adminSetTwoFactor(userId, enabled, admin, ip));
                return;
            }

            if (path.matches("^/users/\\d+/reset-password$")) {
                long userId = parseIdSegment(path.split("/")[2], "user ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                String msg = adminService.adminResetUserPassword(
                        userId, body.getOrDefault("mode", "SET_PASSWORD"), body.get("newPassword"), admin, ip);
                JsonUtil.writeSuccess(resp, 200, msg, null);
                return;
            }

            if (path.matches("^/users/\\d+/status$")) {
                long userId = parseIdSegment(path.split("/")[2], "user ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                Map<String, String> errors = new LinkedHashMap<>();
                AccountStatus status = InputValidator.parseEnum(errors, "status", body.get("status"), AccountStatus.class, "Account status");
                InputValidator.throwIfHasErrors(errors);
                JsonUtil.writeSuccess(resp, 200, "User status updated", adminService.updateUserStatus(userId, status, admin, ip));
                return;
            }

            if (path.matches("^/companies/\\d+/(review|approve|reject|suspend)$")) {
                String[] parts = path.split("/");
                long companyId = parseIdSegment(parts[2], "company ID");
                String action = parts[3];
                @SuppressWarnings("unchecked")
                Map<String, String> body = req.getContentLengthLong() > 0 ? JsonUtil.readBody(req, Map.class) : Map.of();
                VerificationStatus targetStatus = switch (action) {
                    case "approve" -> VerificationStatus.VERIFIED;
                    case "reject" -> VerificationStatus.REJECTED;
                    case "suspend" -> VerificationStatus.SUSPENDED;
                    case "review" -> {
                        Map<String, String> errors = new LinkedHashMap<>();
                        VerificationStatus parsed = InputValidator.parseEnum(errors, "status", body.get("status"), VerificationStatus.class, "Verification status");
                        InputValidator.throwIfHasErrors(errors);
                        yield parsed;
                    }
                    default -> throw new NotFoundException("Unsupported company action");
                };
                JsonUtil.writeSuccess(resp, 200, "Company verification updated",
                        adminService.updateCompanyVerification(companyId, targetStatus, body.get("reason"), admin, ip));
                return;
            }

            if (path.matches("^/materials/\\d+/moderate$")) {
                long materialId = parseIdSegment(path.split("/")[2], "material ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                Map<String, String> errors = new LinkedHashMap<>();
                MaterialAvailability status = InputValidator.parseEnum(errors, "status", body.get("status"), MaterialAvailability.class, "Status");
                InputValidator.throwIfHasErrors(errors);
                JsonUtil.writeSuccess(resp, 200, "Material status moderated", adminService.moderateMaterial(materialId, status, admin, ip));
                return;
            }

            if (path.matches("^/categories/\\d+$")) {
                long catId = parseIdSegment(path.split("/")[2], "category ID");
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                String name = body.get("name") != null ? body.get("name").toString() : null;
                String description = body.get("description") != null ? body.get("description").toString() : null;
                String iconName = body.get("iconName") != null ? body.get("iconName").toString() : null;
                Boolean active = body.get("active") instanceof Boolean b ? b : null;
                JsonUtil.writeSuccess(resp, 200, "Category updated",
                        adminService.updateCategory(catId, name, description, iconName, active, admin, ip));
                return;
            }

            if (path.matches("^/reports/\\d+/resolve$")) {
                long reportId = parseIdSegment(path.split("/")[2], "report ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                Map<String, String> errors = new LinkedHashMap<>();
                ReportStatus status = InputValidator.parseEnum(errors, "status", body.get("status"), ReportStatus.class, "Report status");
                InputValidator.throwIfHasErrors(errors);
                JsonUtil.writeSuccess(resp, 200, "Report updated",
                        adminService.resolveReport(reportId, status, body.get("resolutionNotes"), admin, ip));
                return;
            }

            if ("/settings".equals(path)) {
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 200, "Settings updated", adminService.updateSettings(body, admin, ip));
                return;
            }

            if (path.matches("^/manifests/\\d+/verify$")) {
                long reqId = parseIdSegment(path.split("/")[2], "request ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 200, "Manifest status updated",
                        registry(req).getEcosystemService().adminVerifyManifest(reqId, admin, body.getOrDefault("status", "VERIFIED"), body.get("notes"), ip));
                return;
            }

            if (path.matches("^/materials/\\d+/featured$")) {
                long matId = parseIdSegment(path.split("/")[2], "material ID");
                @SuppressWarnings("unchecked")
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                boolean featured = body.get("featured") instanceof Boolean b && b;
                registry(req).getEcosystemService().adminSetFeatured(matId, admin, featured, ip);
                JsonUtil.writeSuccess(resp, 200, "Material featured state updated", null);
                return;
            }

            if (path.matches("^/support-tickets/\\d+/reply$")) {
                long ticketId = parseIdSegment(path.split("/")[2], "ticket ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 200, "Support ticket updated",
                        registry(req).getEcosystemService().adminReplyTicket(ticketId, admin, body.getOrDefault("status", "RESOLVED"), body.get("adminReply"), ip));
                return;
            }

            if (path.matches("^/contact-messages/\\d+/reply$")) {
                long msgId = parseIdSegment(path.split("/")[2], "contact message ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                var existing = registry(req).getContactAndEmailRepository().findContactMessageById(msgId);
                if (existing == null) {
                    throw new NotFoundException("Contact message not found");
                }
                String replyText = body.get("adminReply");
                String nextStatus = body.getOrDefault("status", "REPLIED").toUpperCase();
                var updated = registry(req).getContactAndEmailRepository().replyContactMessage(msgId, nextStatus, replyText, admin.getId());
                if (replyText != null && !replyText.isBlank()) {
                    registry(req).getEmailService().sendContactReplyEmail(
                            String.valueOf(existing.get("sender_email")),
                            String.valueOf(existing.get("sender_name")),
                            String.valueOf(existing.get("subject")),
                            replyText
                    );
                }
                registry(req).getAuditLogRepository().log(admin.getId(), admin.getEmail(), "CONTACT_REPLIED",
                        "CONTACT_MESSAGE", msgId, "Replied to contact inquiry #" + msgId, ip);
                JsonUtil.writeSuccess(resp, 200, "Reply saved and emailed to sender", updated);
                return;
            }

            throw new NotFoundException("Admin endpoint not found");
        });
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User admin = requireRole(req, UserRole.ADMIN);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if (path.matches("^/users/\\d+$")) {
                long userId = parseIdSegment(path.split("/")[2], "user ID");
                registry(req).getAdminService().deleteUserByAdmin(userId, admin, getClientIp(req));
                JsonUtil.writeSuccess(resp, 200, "User account permanently deleted", null);
                return;
            }
            if (path.matches("^/reviews/\\d+$")) {
                long reviewId = parseIdSegment(path.split("/")[2], "review ID");
                registry(req).getEcosystemService().adminDeleteReview(reviewId, admin, getClientIp(req));
                JsonUtil.writeSuccess(resp, 200, "Review removed", null);
                return;
            }
            throw new NotFoundException("Admin endpoint not found");
        });
    }
}
