package com.recycleconnect.repositories;

import com.recycleconnect.models.Notification;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class NotificationRepository extends BaseRepository {
    public NotificationRepository(DataSource dataSource) {
        super(dataSource);
    }

    public void create(Connection conn, long userId, String type, String title, String message, String refType, Long refId) throws SQLException {
        String sql = """
                INSERT INTO notifications (user_id, type, title, message, reference_type, reference_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, type);
            ps.setString(3, title);
            ps.setString(4, message);
            ps.setString(5, refType);
            setLongOrNull(ps, 6, refId);
            ps.executeUpdate();
        }
    }

    public void create(long userId, String type, String title, String message, String refType, Long refId) {
        try (Connection conn = getConnection()) {
            create(conn, userId, type, title, message, refType, refId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create notification", ex);
        }
    }

    public List<Notification> findByUserId(long userId, int limit) {
        String sql = "SELECT * FROM notifications WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            List<Notification> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load notifications", ex);
        }
    }

    public long countUnread(long userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count unread notifications", ex);
        }
    }

    public boolean markRead(long notificationId, long userId) {
        String sql = "UPDATE notifications SET is_read = TRUE, read_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to mark notification read", ex);
        }
    }

    public void markAllRead(long userId) {
        String sql = "UPDATE notifications SET is_read = TRUE, read_at = CURRENT_TIMESTAMP WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to mark all notifications read", ex);
        }
    }

    private Notification mapRow(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getLong("id"));
        n.setUserId(rs.getLong("user_id"));
        n.setType(rs.getString("type"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setReferenceType(rs.getString("reference_type"));
        n.setReferenceId(getLongOrNull(rs, "reference_id"));
        n.setRead(rs.getBoolean("is_read"));
        n.setReadAt(getInstant(rs, "read_at"));
        n.setCreatedAt(getInstant(rs, "created_at"));
        return n;
    }
}
