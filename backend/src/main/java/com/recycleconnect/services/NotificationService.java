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

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void notify(long userId, String type, String title, String message, String refType, Long refId) {
        notificationRepository.create(userId, type, title, message, refType, refId);
    }

    public void notifyInTransaction(Connection conn, long userId, String type, String title, String message, String refType, Long refId) throws SQLException {
        notificationRepository.create(conn, userId, type, title, message, refType, refId);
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
