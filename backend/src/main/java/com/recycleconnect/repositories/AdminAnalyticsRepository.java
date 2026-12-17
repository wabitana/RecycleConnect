package com.recycleconnect.repositories;

import com.recycleconnect.dto.AdminDashboardDto;
import com.recycleconnect.models.Announcement;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AdminAnalyticsRepository extends BaseRepository {
    public AdminAnalyticsRepository(DataSource dataSource) {
        super(dataSource);
    }

    public AdminDashboardDto loadDashboardStats() {
        AdminDashboardDto dto = new AdminDashboardDto();
        try (Connection conn = getConnection()) {
            dto.setTotalUsers(queryCount(conn, "SELECT COUNT(*) FROM users"));
            dto.setMaterialOwners(queryCount(conn, "SELECT COUNT(*) FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = 'MATERIAL_OWNER'"));
            dto.setIndividualCollectors(queryCount(conn, "SELECT COUNT(*) FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = 'INDIVIDUAL_COLLECTOR'"));
            dto.setTotalCompanies(queryCount(conn, "SELECT COUNT(*) FROM companies"));
            dto.setVerifiedCompanies(queryCount(conn, "SELECT COUNT(*) FROM companies WHERE verification_status = 'VERIFIED'"));
            dto.setPendingCompanyVerifications(queryCount(conn, "SELECT COUNT(*) FROM companies WHERE verification_status IN ('PENDING', 'UNDER_REVIEW')"));
            dto.setTotalMaterials(queryCount(conn, "SELECT COUNT(*) FROM materials WHERE availability_status <> 'REMOVED'"));
            dto.setAvailableMaterials(queryCount(conn, "SELECT COUNT(*) FROM materials WHERE availability_status IN ('AVAILABLE', 'PARTIALLY_RESERVED')"));
            dto.setPendingRequests(queryCount(conn, "SELECT COUNT(*) FROM material_requests WHERE status = 'PENDING'"));
            dto.setCompletedCollections(queryCount(conn, "SELECT COUNT(*) FROM material_requests WHERE status = 'COMPLETED'"));
            dto.setTotalRecycledQuantity(queryDouble(conn, "SELECT COALESCE(SUM(quantity), 0) FROM transactions WHERE transaction_status = 'COMPLETED'"));

            dto.setMaterialsByCategory(queryList(conn, """
                    SELECT c.name AS label, COUNT(m.id) AS count, COALESCE(SUM(m.quantity), 0) AS totalQuantity
                    FROM material_categories c
                    LEFT JOIN materials m ON m.category_id = c.id AND m.availability_status <> 'REMOVED'
                    GROUP BY c.id, c.name
                    ORDER BY count DESC, c.name ASC
                    """));

            dto.setMaterialsByLocation(queryList(conn, """
                    SELECT city AS label, COUNT(*) AS count, COALESCE(SUM(available_quantity), 0) AS availableQuantity
                    FROM materials
                    WHERE availability_status <> 'REMOVED'
                    GROUP BY city
                    ORDER BY count DESC
                    LIMIT 10
                    """));

            dto.setRequestsByStatus(queryList(conn, """
                    SELECT status AS label, COUNT(*) AS count
                    FROM material_requests
                    GROUP BY status
                    ORDER BY count DESC
                    """));

            dto.setMonthlyGrowth(queryList(conn, """
                    SELECT TO_CHAR(created_at, 'YYYY-MM') AS period, COUNT(*) AS usersCount
                    FROM users
                    GROUP BY TO_CHAR(created_at, 'YYYY-MM')
                    ORDER BY period ASC
                    LIMIT 12
                    """));

            dto.setRecentActivity(queryList(conn, """
                    SELECT id, actor_email AS actorEmail, action, entity_type AS entityType, summary, created_at AS createdAt
                    FROM audit_logs
                    ORDER BY created_at DESC, id DESC
                    LIMIT 10
                    """));
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load admin dashboard statistics", ex);
        }
        return dto;
    }

    public Map<String, Object> loadPublicStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        try (Connection conn = getConnection()) {
            stats.put("availableMaterials", queryCount(conn, "SELECT COUNT(*) FROM materials WHERE availability_status IN ('AVAILABLE', 'PARTIALLY_RESERVED')"));
            stats.put("verifiedCompanies", queryCount(conn, "SELECT COUNT(*) FROM companies WHERE verification_status = 'VERIFIED'"));
            stats.put("completedCollections", queryCount(conn, "SELECT COUNT(*) FROM material_requests WHERE status = 'COMPLETED'"));
            stats.put("totalRecycledQuantity", queryDouble(conn, "SELECT COALESCE(SUM(quantity), 0) FROM transactions WHERE transaction_status = 'COMPLETED'"));
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load public stats", ex);
        }
        return stats;
    }

    public Map<String, String> getSettings() {
        String sql = "SELECT setting_key, setting_value FROM system_settings ORDER BY setting_key";
        Map<String, String> map = new LinkedHashMap<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }
            return map;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch system settings", ex);
        }
    }

    public void upsertSetting(String key, String value, long adminId) {
        String updateSql = "UPDATE system_settings SET setting_value = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE setting_key = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, value);
            ps.setLong(2, adminId);
            ps.setString(3, key);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                try (PreparedStatement insertPs = conn.prepareStatement(
                        "INSERT INTO system_settings (setting_key, setting_value, updated_by) VALUES (?, ?, ?)")) {
                    insertPs.setString(1, key);
                    insertPs.setString(2, value);
                    insertPs.setLong(3, adminId);
                    insertPs.executeUpdate();
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update setting", ex);
        }
    }

    public List<Announcement> listAnnouncements(boolean activeOnly) {
        String sql = "SELECT * FROM announcements " + (activeOnly ? "WHERE is_active = TRUE " : "") + "ORDER BY created_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Announcement> list = new ArrayList<>();
            while (rs.next()) {
                Announcement a = new Announcement();
                a.setId(rs.getLong("id"));
                a.setTitle(rs.getString("title"));
                a.setContent(rs.getString("content"));
                a.setAudience(rs.getString("audience"));
                a.setActive(rs.getBoolean("is_active"));
                a.setCreatedBy(rs.getLong("created_by"));
                a.setCreatedAt(getInstant(rs, "created_at"));
                a.setUpdatedAt(getInstant(rs, "updated_at"));
                list.add(a);
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to list announcements", ex);
        }
    }

    public Announcement createAnnouncement(String title, String content, String audience, long adminId) {
        String sql = "INSERT INTO announcements (title, content, audience, is_active, created_by) VALUES (?, ?, ?, TRUE, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, content);
            ps.setString(3, audience != null && !audience.isBlank() ? audience : "ALL");
            ps.setLong(4, adminId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    Announcement a = new Announcement();
                    a.setId(keys.getLong(1));
                    a.setTitle(title);
                    a.setContent(content);
                    a.setAudience(audience != null ? audience : "ALL");
                    a.setActive(true);
                    a.setCreatedBy(adminId);
                    return a;
                }
                throw new SQLException("Failed to create announcement");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create announcement", ex);
        }
    }

    private long queryCount(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    private double queryDouble(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        }
    }

    private List<Map<String, Object>> queryList(Connection conn, String sql) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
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
        return rows;
    }
}
