package com.recycleconnect.controllers;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/api/notifications", "/api/notifications/*"})
public class NotificationServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            int limit = Math.min(100, Math.max(1, getIntParam(req, "limit", 30)));
            JsonUtil.writeSuccess(resp, 200, "Notifications loaded",
                    registry(req).getNotificationService().getUserNotifications(actor.getId(), limit));
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if ("/read-all".equals(path)) {
                registry(req).getNotificationService().markAllAsRead(actor.getId());
                JsonUtil.writeSuccess(resp, 200, "All notifications marked as read", null);
                return;
            }
            if (path.matches("^/\\d+/read$")) {
                long id = parseIdSegment(path.split("/")[1], "notification ID");
                registry(req).getNotificationService().markAsRead(id, actor.getId());
                JsonUtil.writeSuccess(resp, 200, "Notification marked as read", null);
                return;
            }
            throw new NotFoundException("Notification endpoint not found");
        });
    }
}
