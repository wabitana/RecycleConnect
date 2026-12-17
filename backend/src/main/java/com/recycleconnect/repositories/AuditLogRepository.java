package com.recycleconnect.repositories;

import com.recycleconnect.models.AuditLog;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AuditLogRepository extends BaseRepository {
    public AuditLogRepository(DataSource dataSource) {
        super(dataSource);
    }

    public void log(Long actorId, String actorEmail, String action, String entityType, Long entityId, String summary, String ipAddress) {
        String sql = """
                INSERT INTO audit_logs (actor_id, actor_email, action, entity_type, entity_id, summary, ip_address)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setLongOrNull(ps, 1, actorId);
            ps.setString(2, actorEmail);
            ps.setString(3, action);
            ps.setString(4, entityType);
            setLongOrNull(ps, 5, entityId);
            ps.setString(6, summary);
            ps.setString(7, ipAddress);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to write audit log", ex);
        }
    }

    public List<AuditLog> findPaged(String action, int page, int pageSize) {
        StringBuilder sql = new StringBuilder("SELECT * FROM audit_logs WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (action != null && !action.isBlank()) {
            sql.append(" AND action = ? ");
            params.add(action.trim());
        }
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<AuditLog> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setId(rs.getLong("id"));
                    log.setActorId(getLongOrNull(rs, "actor_id"));
                    log.setActorEmail(rs.getString("actor_email"));
                    log.setAction(rs.getString("action"));
                    log.setEntityType(rs.getString("entity_type"));
                    log.setEntityId(getLongOrNull(rs, "entity_id"));
                    log.setSummary(rs.getString("summary"));
                    log.setIpAddress(rs.getString("ip_address"));
                    log.setCreatedAt(getInstant(rs, "created_at"));
                    list.add(log);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to query audit logs", ex);
        }
    }

    public long count(String action) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM audit_logs WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (action != null && !action.isBlank()) {
            sql.append(" AND action = ? ");
            params.add(action.trim());
        }
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count audit logs", ex);
        }
    }
}
