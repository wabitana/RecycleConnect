package com.recycleconnect.repositories;

import com.recycleconnect.models.MaterialCategory;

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

public class MaterialCategoryRepository extends BaseRepository {
    public MaterialCategoryRepository(DataSource dataSource) {
        super(dataSource);
    }

    public List<MaterialCategory> findAll(boolean activeOnly) {
        String sql = """
                SELECT c.id, c.name, c.slug, c.description, c.icon_name, c.is_active, c.created_at, c.updated_at,
                       COUNT(m.id) AS material_count
                FROM material_categories c
                LEFT JOIN materials m ON m.category_id = c.id AND m.availability_status IN ('AVAILABLE', 'PARTIALLY_RESERVED')
                """ + (activeOnly ? " WHERE c.is_active = TRUE " : "") + """
                GROUP BY c.id, c.name, c.slug, c.description, c.icon_name, c.is_active, c.created_at, c.updated_at
                ORDER BY c.id ASC
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<MaterialCategory> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to fetch material categories", ex);
        }
    }

    public Optional<MaterialCategory> findById(long id) {
        String sql = """
                SELECT c.id, c.name, c.slug, c.description, c.icon_name, c.is_active, c.created_at, c.updated_at,
                       0 AS material_count
                FROM material_categories c WHERE c.id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load category", ex);
        }
    }

    public MaterialCategory create(String name, String slug, String description, String iconName) {
        String sql = """
                INSERT INTO material_categories (name, slug, description, icon_name, is_active)
                VALUES (?, ?, ?, ?, TRUE)
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, slug);
            ps.setString(3, description);
            ps.setString(4, iconName != null ? iconName : "Package");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("Failed to create category");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create category", ex);
        }
    }

    public void update(long id, String name, String slug, String description, String iconName, boolean active) {
        String sql = """
                UPDATE material_categories
                SET name = ?, slug = ?, description = ?, icon_name = ?, is_active = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, slug);
            ps.setString(3, description);
            ps.setString(4, iconName != null ? iconName : "Package");
            ps.setBoolean(5, active);
            ps.setLong(6, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update category", ex);
        }
    }

    public void setActive(long id, boolean active) {
        String sql = "UPDATE material_categories SET is_active = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update category status", ex);
        }
    }

    private MaterialCategory mapRow(ResultSet rs) throws SQLException {
        MaterialCategory cat = new MaterialCategory();
        cat.setId(rs.getLong("id"));
        cat.setName(rs.getString("name"));
        cat.setSlug(rs.getString("slug"));
        cat.setDescription(rs.getString("description"));
        cat.setIconName(rs.getString("icon_name"));
        cat.setActive(rs.getBoolean("is_active"));
        cat.setMaterialCount(rs.getLong("material_count"));
        cat.setCreatedAt(getInstant(rs, "created_at"));
        cat.setUpdatedAt(getInstant(rs, "updated_at"));
        return cat;
    }
}
