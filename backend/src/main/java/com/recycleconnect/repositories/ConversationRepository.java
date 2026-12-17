package com.recycleconnect.repositories;

import com.recycleconnect.models.Conversation;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ConversationRepository extends BaseRepository {
    public ConversationRepository(DataSource dataSource) {
        super(dataSource);
    }

    public long createIfNotExists(Connection conn, long requestId, long materialId, long ownerId, long requesterId) throws SQLException {
        Optional<Long> existing = findIdByRequestId(conn, requestId);
        if (existing.isPresent()) {
            return existing.get();
        }
        String sql = """
                INSERT INTO conversations (request_id, material_id, owner_id, requester_id, last_message_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, requestId);
            ps.setLong(2, materialId);
            ps.setLong(3, ownerId);
            ps.setLong(4, requesterId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Failed to create conversation");
            }
        }
    }

    public long createIfNotExists(long requestId, long materialId, long ownerId, long requesterId) {
        try (Connection conn = getConnection()) {
            return createIfNotExists(conn, requestId, materialId, ownerId, requesterId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create conversation", ex);
        }
    }

    private Optional<Long> findIdByRequestId(Connection conn, long requestId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM conversations WHERE request_id = ?")) {
            ps.setLong(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong("id")) : Optional.empty();
            }
        }
    }

    public Optional<Conversation> findById(long id) {
        String sql = """
                SELECT c.*, m.title AS material_title, owner.full_name AS owner_name,
                       req.full_name AS requester_name, r.status AS request_status,
                       '' AS last_message_body, 0 AS unread_count
                FROM conversations c
                JOIN materials m ON c.material_id = m.id
                JOIN users owner ON c.owner_id = owner.id
                JOIN users req ON c.requester_id = req.id
                JOIN material_requests r ON c.request_id = r.id
                WHERE c.id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load conversation", ex);
        }
    }

    public List<Conversation> findByUserId(long userId) {
        String sql = """
                SELECT c.*, m.title AS material_title, owner.full_name AS owner_name,
                       req.full_name AS requester_name, r.status AS request_status,
                       (SELECT body FROM messages msg WHERE msg.conversation_id = c.id ORDER BY msg.created_at DESC LIMIT 1) AS last_message_body,
                       (SELECT COUNT(*) FROM messages msg WHERE msg.conversation_id = c.id AND msg.sender_id <> ? AND msg.is_read = FALSE) AS unread_count
                FROM conversations c
                JOIN materials m ON c.material_id = m.id
                JOIN users owner ON c.owner_id = owner.id
                JOIN users req ON c.requester_id = req.id
                JOIN material_requests r ON c.request_id = r.id
                WHERE c.owner_id = ? OR c.requester_id = ?
                ORDER BY COALESCE(c.last_message_at, c.created_at) DESC
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            ps.setLong(3, userId);
            List<Conversation> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to list conversations", ex);
        }
    }

    public void touchLastMessage(long conversationId) {
        String sql = "UPDATE conversations SET last_message_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, conversationId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update conversation timestamp", ex);
        }
    }

    private Conversation mapRow(ResultSet rs) throws SQLException {
        Conversation c = new Conversation();
        c.setId(rs.getLong("id"));
        c.setRequestId(rs.getLong("request_id"));
        c.setMaterialId(rs.getLong("material_id"));
        c.setMaterialTitle(rs.getString("material_title"));
        c.setOwnerId(rs.getLong("owner_id"));
        c.setOwnerName(rs.getString("owner_name"));
        c.setRequesterId(rs.getLong("requester_id"));
        c.setRequesterName(rs.getString("requester_name"));
        c.setRequestStatus(rs.getString("request_status"));
        c.setLastMessageBody(rs.getString("last_message_body"));
        c.setUnreadCount(rs.getLong("unread_count"));
        c.setLastMessageAt(getInstant(rs, "last_message_at"));
        c.setCreatedAt(getInstant(rs, "created_at"));
        return c;
    }
}
