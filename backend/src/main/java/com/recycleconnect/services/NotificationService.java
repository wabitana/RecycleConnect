package com.recycleconnect.services;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Notification;
import com.recycleconnect.repositories.NotificationRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NotificationService {
    private final NotificationRepository notificationRepository;
    private EmailService emailService;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public NotificationService(NotificationRepository notificationRepository, EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
    }

    public void setEmailService(EmailService emailService) {
        this.emailService = emailService;
    }

    public void notify(long userId, String type, String title, String message, String refType, Long refId) {
        notificationRepository.create(userId, type, title, message, refType, refId);
        dispatchEmail(userId, type, title, message, refType, refId);
    }

    public void notifyInTransaction(Connection conn, long userId, String type, String title, String message, String refType, Long refId) throws SQLException {
        notificationRepository.create(conn, userId, type, title, message, refType, refId);
        dispatchEmail(userId, type, title, message, refType, refId);
    }

    private void dispatchEmail(long userId, String type, String title, String message, String refType, Long refId) {
        if (emailService == null) {
            return;
        }
        String ctaPath = "/dashboard/notifications";
        if ("MATERIAL".equalsIgnoreCase(refType) && refId != null) {
            ctaPath = "/materials/" + refId;
        } else if ("CONVERSATION".equalsIgnoreCase(refType) && refId != null) {
            ctaPath = "/dashboard/messages?conversationId=" + refId;
        } else if ("WANTED_REQUEST".equalsIgnoreCase(refType)) {
            ctaPath = "/market-hub";
        }
        emailService.sendNotificationEmail(userId, type, title, message, ctaPath);
    }

    public Map<String, Object> getUserNotifications(long userId, int limit) {
        List<Notification> items = notificationRepository.findByUserId(userId, limit);
        long unreadCount = notificationRepository.countUnread(userId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("unreadCount", unreadCount);
        return result;
    }

    public void markAsRead(long notificationId, long userId) {
        if (!notificationRepository.markRead(notificationId, userId)) {
            throw new NotFoundException("Notification not found");
        }
    }

    public void markAllAsRead(long userId) {
        notificationRepository.markAllRead(userId);
    }
}
