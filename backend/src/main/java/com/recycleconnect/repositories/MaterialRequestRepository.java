package com.recycleconnect.repositories;

import com.recycleconnect.enums.RequestStatus;
import com.recycleconnect.enums.RequestType;
import com.recycleconnect.models.MaterialRequest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MaterialRequestRepository extends BaseRepository {
    private static final String BASE_SELECT = """
            SELECT r.*, m.title AS material_title, m.unit AS material_unit, m.city AS material_city,
                   m.owner_id AS owner_id, owner.full_name AS owner_name,
                   req_user.full_name AS requester_name, req_user.email AS requester_email,
                   rl.name AS requester_role, comp.company_name AS company_name,
                   conv.id AS conversation_id
            FROM material_requests r
            JOIN materials m ON r.material_id = m.id
            JOIN users owner ON m.owner_id = owner.id
            JOIN users req_user ON r.requester_id = req_user.id
            JOIN roles rl ON req_user.role_id = rl.id
            LEFT JOIN companies comp ON r.company_id = comp.id
            LEFT JOIN conversations conv ON conv.request_id = r.id
            """;

    public MaterialRequestRepository(DataSource dataSource) {
        super(dataSource);
    }

    public MaterialRequest create(Connection conn, MaterialRequest req) throws SQLException {
        String sql = """
                INSERT INTO material_requests (
                    material_id, requester_id, company_id, requested_quantity, proposed_price, currency,
                    request_type, message, status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, req.getMaterialId());
            ps.setLong(2, req.getRequesterId());
            setLongOrNull(ps, 3, req.getCompanyId());
            ps.setBigDecimal(4, req.getRequestedQuantity());
            ps.setBigDecimal(5, req.getProposedPrice());
            ps.setString(6, req.getCurrency() != null ? req.getCurrency() : "ETB");
            ps.setString(7, req.getRequestType().name());
            ps.setString(8, req.getMessage());
            ps.setString(9, RequestStatus.PENDING.name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(conn, keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("Creating material request failed");
            }
        }
    }

    public Optional<MaterialRequest> findById(long id) {
        try (Connection conn = getConnection()) {
            return findById(conn, id);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load material request", ex);
        }
    }

    public Optional<MaterialRequest> findById(Connection conn, long id) throws SQLException {
        String sql = BASE_SELECT + " WHERE r.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<MaterialRequest> findByIdForUpdate(Connection conn, long id) throws SQLException {
        String lockSql = "SELECT id FROM material_requests WHERE id = ? FOR UPDATE";
        try (PreparedStatement lockPs = conn.prepareStatement(lockSql)) {
            lockPs.setLong(1, id);
            try (ResultSet lockRs = lockPs.executeQuery()) {
                if (!lockRs.next()) {
                    return Optional.empty();
                }
            }
        }
        return findById(conn, id);
    }

    public List<MaterialRequest> findByRequester(long requesterId, String status, int page, int pageSize) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE r.requester_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(requesterId);
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY r.created_at DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);
        return executeList(sql.toString(), params);
    }

    public long countByRequester(long requesterId, String status) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM material_requests r WHERE r.requester_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(requesterId);
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        return executeCount(sql.toString(), params);
    }

    public List<MaterialRequest> findIncomingForOwner(long ownerId, String status, int page, int pageSize) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE m.owner_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(ownerId);
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY r.created_at DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);
        return executeList(sql.toString(), params);
    }

    public long countIncomingForOwner(long ownerId, String status) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM material_requests r JOIN materials m ON r.material_id = m.id WHERE m.owner_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(ownerId);
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        return executeCount(sql.toString(), params);
    }

    public List<MaterialRequest> findAllForAdmin(String status, String search, int page, int pageSize) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(m.title) LIKE LOWER(?) OR LOWER(req_user.full_name) LIKE LOWER(?) OR LOWER(owner.full_name) LIKE LOWER(?)) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY r.created_at DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);
        return executeList(sql.toString(), params);
    }

    public long countAllForAdmin(String status, String search) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) FROM material_requests r
                JOIN materials m ON r.material_id = m.id
                JOIN users owner ON m.owner_id = owner.id
                JOIN users req_user ON r.requester_id = req_user.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(m.title) LIKE LOWER(?) OR LOWER(req_user.full_name) LIKE LOWER(?) OR LOWER(owner.full_name) LIKE LOWER(?)) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return executeCount(sql.toString(), params);
    }

    public void updateTransition(Connection conn, long requestId, RequestStatus status, String ownerNotes, Instant scheduledAt) throws SQLException {
        String timestampCol = switch (status) {
            case ACCEPTED -> "accepted_at";
            case READY_FOR_COLLECTION -> "ready_at";
            case COMPLETED -> "completed_at";
            case CANCELLED -> "cancelled_at";
            default -> null;
        };
        StringBuilder sql = new StringBuilder("UPDATE material_requests SET status = ?, updated_at = CURRENT_TIMESTAMP");
        if (ownerNotes != null) {
            sql.append(", owner_notes = ?");
        }
        if (scheduledAt != null) {
            sql.append(", collection_scheduled_at = ?");
        }
        if (timestampCol != null) {
            sql.append(", ").append(timestampCol).append(" = CURRENT_TIMESTAMP");
        }
        sql.append(" WHERE id = ?");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setString(idx++, status.name());
            if (ownerNotes != null) {
                ps.setString(idx++, ownerNotes);
            }
            if (scheduledAt != null) {
                setInstant(ps, idx++, scheduledAt);
            }
            ps.setLong(idx, requestId);
            ps.executeUpdate();
        }
    }

    private List<MaterialRequest> executeList(String sql, List<Object> params) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<MaterialRequest> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to query material requests", ex);
        }
    }

    private long executeCount(String sql, List<Object> params) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count material requests", ex);
        }
    }

    private MaterialRequest mapRow(ResultSet rs) throws SQLException {
        MaterialRequest r = new MaterialRequest();
        r.setId(rs.getLong("id"));
        r.setMaterialId(rs.getLong("material_id"));
        r.setMaterialTitle(rs.getString("material_title"));
        r.setMaterialUnit(rs.getString("material_unit"));
        r.setMaterialCity(rs.getString("material_city"));
        r.setOwnerId(rs.getLong("owner_id"));
        r.setOwnerName(rs.getString("owner_name"));
        r.setRequesterId(rs.getLong("requester_id"));
        r.setRequesterName(rs.getString("requester_name"));
        r.setRequesterEmail(rs.getString("requester_email"));
        r.setRequesterRole(rs.getString("requester_role"));
        r.setCompanyId(getLongOrNull(rs, "company_id"));
        r.setCompanyName(rs.getString("company_name"));
        r.setRequestedQuantity(rs.getBigDecimal("requested_quantity"));
        r.setProposedPrice(rs.getBigDecimal("proposed_price"));
        r.setCurrency(rs.getString("currency"));
        r.setRequestType(RequestType.valueOf(rs.getString("request_type")));
        r.setMessage(rs.getString("message"));
        r.setOwnerNotes(rs.getString("owner_notes"));
        r.setStatus(RequestStatus.valueOf(rs.getString("status")));
        r.setCollectionScheduledAt(getInstant(rs, "collection_scheduled_at"));
        r.setAcceptedAt(getInstant(rs, "accepted_at"));
        r.setReadyAt(getInstant(rs, "ready_at"));
        r.setCompletedAt(getInstant(rs, "completed_at"));
        r.setCancelledAt(getInstant(rs, "cancelled_at"));
        r.setCreatedAt(getInstant(rs, "created_at"));
        r.setUpdatedAt(getInstant(rs, "updated_at"));
        r.setConversationId(getLongOrNull(rs, "conversation_id"));
        return r;
    }
}
