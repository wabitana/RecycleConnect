package com.recycleconnect.repositories;

import com.recycleconnect.models.Message;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class MessageRepository extends BaseRepository {
    public MessageRepository(DataSource dataSource) {
        super(dataSource);
    }

    public Message create(long conversationId, long senderId, String body) {
        String sql = "INSERT INTO messages (conversation_id, sender_id, body) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, conversationId);
            ps.setLong(2, senderId);
            ps.setString(3, body);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(conn, keys.getLong(1));
                }
                throw new SQLException("Failed to create message");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to send message", ex);
        }
    }

    public List<Message> findByConversationId(long conversationId) {
        String sql = """
                SELECT m.*, u.full_name AS sender_name
                FROM messages m
                JOIN users u ON m.sender_id = u.id
                WHERE m.conversation_id = ?
                ORDER BY m.created_at ASC, m.id ASC
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, conversationId);
            List<Message> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load messages", ex);
        }
    }

    public void markConversationMessagesAsRead(long conversationId, long readerUserId) {
        String sql = """
                UPDATE messages
                SET is_read = TRUE, read_at = CURRENT_TIMESTAMP
                WHERE conversation_id = ? AND sender_id <> ? AND is_read = FALSE
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, conversationId);
            ps.setLong(2, readerUserId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to mark messages as read", ex);
        }
    }

    private Message findById(Connection conn, long id) throws SQLException {
        String sql = """
                SELECT m.*, u.full_name AS sender_name
                FROM messages m JOIN users u ON m.sender_id = u.id WHERE m.id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                throw new SQLException("Message not found after insert");
            }
        }
    }

    private Message mapRow(ResultSet rs) throws SQLException {
        Message m = new Message();
        m.setId(rs.getLong("id"));
        m.setConversationId(rs.getLong("conversation_id"));
        m.setSenderId(rs.getLong("sender_id"));
        m.setSenderName(rs.getString("sender_name"));
        m.setBody(rs.getString("body"));
        m.setRead(rs.getBoolean("is_read"));
        m.setReadAt(getInstant(rs, "read_at"));
        m.setCreatedAt(getInstant(rs, "created_at"));
        return m;
    }
}
