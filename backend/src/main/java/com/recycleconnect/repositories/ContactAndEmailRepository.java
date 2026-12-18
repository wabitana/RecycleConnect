package com.recycleconnect.repositories;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ContactAndEmailRepository extends BaseRepository {
    public ContactAndEmailRepository(DataSource dataSource) {
        super(dataSource);
    }

    public void logEmailDelivery(String recipientEmail, String subject, String templateType, String status, String errorMessage) {
        String sql = """
                INSERT INTO email_logs (recipient_email, subject, template_type, status, error_message)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, recipientEmail);
            ps.setString(2, subject);
            ps.setString(3, templateType);
            ps.setString(4, status);
            ps.setString(5, errorMessage);
            ps.executeUpdate();
        } catch (SQLException ex) {
            // Do not crash caller on audit log failure
        }
    }

    public List<Map<String, Object>> listEmailLogs(int limit) {
        String sql = "SELECT * FROM email_logs ORDER BY created_at DESC LIMIT ?";
        return queryList(sql, List.of(limit));
    }

    public Map<String, Object> createContactMessage(String name, String email, String phone, String subject,
                                                    String category, String message, Long userId) {
        String sql = """
                INSERT INTO contact_messages (sender_name, sender_email, sender_phone, subject, category, message, user_id, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'NEW')
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setString(4, subject);
            ps.setString(5, category);
            ps.setString(6, message);
            setLongOrNull(ps, 7, userId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    return queryList("SELECT * FROM contact_messages WHERE id = ?", List.of(id)).get(0);
                }
                throw new SQLException("No contact message ID generated");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to save contact message", ex);
        }
    }

    public List<Map<String, Object>> listContactMessages() {
        return queryList("SELECT * FROM contact_messages ORDER BY created_at DESC LIMIT 100", List.of());
    }

    public Map<String, Object> findContactMessageById(long id) {
        List<Map<String, Object>> rows = queryList("SELECT * FROM contact_messages WHERE id = ?", List.of(id));
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Map<String, Object> replyContactMessage(long id, String status, String adminReply, long adminId) {
        String sql = """
                UPDATE contact_messages
                SET status = ?, admin_reply = ?, replied_by = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, adminReply);
            ps.setLong(3, adminId);
            ps.setLong(4, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to reply to contact message", ex);
        }
        return findContactMessageById(id);
    }

    public Map<String, Object> findUserNotificationTarget(long userId) {
        List<Map<String, Object>> rows = queryList("""
                SELECT id, full_name, email, email_notifications_enabled
                FROM users
                WHERE id = ?
                """, List.of(userId));
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<Map<String, Object>> findMatchingSavedSearchSubscribers(long categoryId, String city, String title,
                                                                      String description, BigDecimal price, BigDecimal qty,
                                                                      long excludeUserId) {
        StringBuilder combined = new StringBuilder();
        if (title != null) combined.append(title).append(' ');
        if (description != null) combined.append(description);
        String textLower = combined.toString().toLowerCase();

        List<Map<String, Object>> candidates = queryList("""
                SELECT ss.*, u.email, u.full_name, u.email_notifications_enabled
                FROM saved_searches ss
                JOIN users u ON ss.user_id = u.id
                WHERE ss.notify_enabled = TRUE
                  AND u.account_status = 'ACTIVE'
                  AND ss.user_id <> ?
                  AND (ss.category_id IS NULL OR ss.category_id = ?)
                """, List.of(excludeUserId, categoryId));

        List<Map<String, Object>> matched = new ArrayList<>();
        for (Map<String, Object> row : candidates) {
            Object cityObj = row.get("city");
            if (cityObj != null && !cityObj.toString().isBlank()) {
                if (city == null || !city.toLowerCase().contains(cityObj.toString().trim().toLowerCase())) {
                    continue;
                }
            }
            Object kwObj = row.get("keyword");
            if (kwObj != null && !kwObj.toString().isBlank()) {
                if (!textLower.contains(kwObj.toString().trim().toLowerCase())) {
                    continue;
                }
            }
            Object maxPriceObj = row.get("max_price");
            if (maxPriceObj instanceof Number n && price != null && price.doubleValue() > n.doubleValue()) {
                continue;
            }
            Object minQtyObj = row.get("min_quantity");
            if (minQtyObj instanceof Number n && qty != null && qty.doubleValue() < n.doubleValue()) {
                continue;
            }
            matched.add(row);
        }
        return matched;
    }

    private List<Map<String, Object>> queryList(String sql, List<Object> params) {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                var meta = rs.getMetaData();
                int cols = meta.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= cols; i++) {
                        row.put(meta.getColumnLabel(i), rs.getObject(i));
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Contact/email query failed: " + ex.getMessage(), ex);
        }
        return rows;
    }
}
