package com.recycleconnect.repositories;

import com.recycleconnect.enums.ReportStatus;
import com.recycleconnect.models.Report;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReportRepository extends BaseRepository {
    public ReportRepository(DataSource dataSource) {
        super(dataSource);
    }

    public Report create(long reporterId, String targetType, long targetId, String reason, String details) {
        String sql = """
                INSERT INTO reports (reporter_id, target_type, target_id, reason, details, status)
                VALUES (?, ?, ?, ?, ?, 'OPEN')
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, reporterId);
            ps.setString(2, targetType.toUpperCase());
            ps.setLong(3, targetId);
            ps.setString(4, reason);
            ps.setString(5, details);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("Failed to create report");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create report", ex);
        }
    }

    public Optional<Report> findById(long id) {
        String sql = """
                SELECT r.*, u.full_name AS reporter_name
                FROM reports r JOIN users u ON r.reporter_id = u.id WHERE r.id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load report", ex);
        }
    }

    public List<Report> findAll(String status, int page, int pageSize) {
        StringBuilder sql = new StringBuilder("""
                SELECT r.*, u.full_name AS reporter_name
                FROM reports r JOIN users u ON r.reporter_id = u.id WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY r.created_at DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<Report> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to list reports", ex);
        }
    }

    public long countAll(String status) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM reports WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (status != null && !status.isBlank()) {
            sql.append(" AND status = ? ");
            params.add(status.trim().toUpperCase());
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
            throw new IllegalStateException("Failed to count reports", ex);
        }
    }

    public void updateResolution(long id, ReportStatus status, String notes, long adminId) {
        String sql = """
                UPDATE reports
                SET status = ?, resolution_notes = ?, resolved_by = ?, resolved_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, notes);
            ps.setLong(3, adminId);
            ps.setLong(4, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update report", ex);
        }
    }

    private Report mapRow(ResultSet rs) throws SQLException {
        Report r = new Report();
        r.setId(rs.getLong("id"));
        r.setReporterId(rs.getLong("reporter_id"));
        r.setReporterName(rs.getString("reporter_name"));
        r.setTargetType(rs.getString("target_type"));
        r.setTargetId(rs.getLong("target_id"));
        r.setReason(rs.getString("reason"));
        r.setDetails(rs.getString("details"));
        r.setStatus(ReportStatus.valueOf(rs.getString("status")));
        r.setResolutionNotes(rs.getString("resolution_notes"));
        r.setResolvedBy(getLongOrNull(rs, "resolved_by"));
        r.setResolvedAt(getInstant(rs, "resolved_at"));
        r.setCreatedAt(getInstant(rs, "created_at"));
        r.setUpdatedAt(getInstant(rs, "updated_at"));
        return r;
    }
}
