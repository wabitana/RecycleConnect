package com.recycleconnect.repositories;

import com.recycleconnect.dto.MaterialFilter;
import com.recycleconnect.enums.MaterialAvailability;
import com.recycleconnect.enums.MaterialCondition;
import com.recycleconnect.enums.MaterialQuality;
import com.recycleconnect.enums.PricingType;
import com.recycleconnect.models.Material;
import com.recycleconnect.models.MaterialImage;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MaterialRepository extends BaseRepository {
    private static final String BASE_SELECT = """
            SELECT m.*, c.name AS category_name, u.full_name AS owner_name, u.city AS owner_city
            FROM materials m
            JOIN material_categories c ON m.category_id = c.id
            JOIN users u ON m.owner_id = u.id
            """;

    public MaterialRepository(DataSource dataSource) {
        super(dataSource);
    }

    public Material create(Material m) {
        String sql = """
                INSERT INTO materials (
                    owner_id, category_id, title, description, quantity, available_quantity, reserved_quantity,
                    unit, quality, condition, pricing_type, expected_price, currency,
                    city, region, country, address_details, collection_instructions, availability_status, is_featured
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, m.getOwnerId());
            ps.setLong(2, m.getCategoryId());
            ps.setString(3, m.getTitle());
            ps.setString(4, m.getDescription());
            ps.setBigDecimal(5, m.getQuantity());
            ps.setBigDecimal(6, m.getAvailableQuantity());
            ps.setBigDecimal(7, m.getReservedQuantity() != null ? m.getReservedQuantity() : BigDecimal.ZERO);
            ps.setString(8, m.getUnit());
            ps.setString(9, m.getQuality().name());
            ps.setString(10, m.getCondition().name());
            ps.setString(11, m.getPricingType().name());
            ps.setBigDecimal(12, m.getExpectedPrice() != null ? m.getExpectedPrice() : BigDecimal.ZERO);
            ps.setString(13, m.getCurrency() != null ? m.getCurrency() : "ETB");
            ps.setString(14, m.getCity());
            ps.setString(15, m.getRegion());
            ps.setString(16, m.getCountry() != null ? m.getCountry() : "Ethiopia");
            ps.setString(17, m.getAddressDetails());
            ps.setString(18, m.getCollectionInstructions());
            ps.setString(19, (m.getAvailabilityStatus() != null ? m.getAvailabilityStatus() : MaterialAvailability.AVAILABLE).name());
            ps.setBoolean(20, m.isFeatured());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("Creating material failed, no ID returned");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create material", ex);
        }
    }

    public Optional<Material> findById(long id) {
        String sql = BASE_SELECT + " WHERE m.id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Material m = mapRow(rs);
                    m.setImages(findImagesByMaterialId(conn, m.getId()));
                    return Optional.of(m);
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load material by id", ex);
        }
    }

    public Optional<Material> findByIdForUpdate(Connection conn, long id) throws SQLException {
        String sql = BASE_SELECT + " WHERE m.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public void update(Material m) {
        String sql = """
                UPDATE materials
                SET category_id = ?, title = ?, description = ?, quantity = ?, available_quantity = ?,
                    unit = ?, quality = ?, condition = ?, pricing_type = ?, expected_price = ?, currency = ?,
                    city = ?, region = ?, country = ?, address_details = ?, collection_instructions = ?,
                    availability_status = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, m.getCategoryId());
            ps.setString(2, m.getTitle());
            ps.setString(3, m.getDescription());
            ps.setBigDecimal(4, m.getQuantity());
            ps.setBigDecimal(5, m.getAvailableQuantity());
            ps.setString(6, m.getUnit());
            ps.setString(7, m.getQuality().name());
            ps.setString(8, m.getCondition().name());
            ps.setString(9, m.getPricingType().name());
            ps.setBigDecimal(10, m.getExpectedPrice());
            ps.setString(11, m.getCurrency());
            ps.setString(12, m.getCity());
            ps.setString(13, m.getRegion());
            ps.setString(14, m.getCountry());
            ps.setString(15, m.getAddressDetails());
            ps.setString(16, m.getCollectionInstructions());
            ps.setString(17, m.getAvailabilityStatus().name());
            ps.setLong(18, m.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update material", ex);
        }
    }

    public void updateQuantitiesAndStatus(Connection conn, long materialId, BigDecimal availableQty, BigDecimal reservedQty, MaterialAvailability status) throws SQLException {
        String sql = """
                UPDATE materials
                SET available_quantity = ?, reserved_quantity = ?, availability_status = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, availableQty);
            ps.setBigDecimal(2, reservedQty);
            ps.setString(3, status.name());
            ps.setLong(4, materialId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(long materialId, MaterialAvailability status) {
        String sql = "UPDATE materials SET availability_status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, materialId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update material availability", ex);
        }
    }

    public void incrementViewCount(long materialId) {
        String sql = "UPDATE materials SET view_count = view_count + 1 WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, materialId);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public List<Material> search(MaterialFilter filter, boolean includeNonPublic) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilterClause(sql, params, filter, includeNonPublic);
        sql.append(resolveOrderBy(filter.getSortBy()));
        sql.append(" LIMIT ? OFFSET ?");
        params.add(filter.getPageSize());
        params.add((filter.getPage() - 1) * filter.getPageSize());

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<Material> results = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Material m = mapRow(rs);
                    m.setImages(findImagesByMaterialId(conn, m.getId()));
                    results.add(m);
                }
            }
            return results;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to search materials", ex);
        }
    }

    public long count(MaterialFilter filter, boolean includeNonPublic) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM materials m JOIN material_categories c ON m.category_id = c.id JOIN users u ON m.owner_id = u.id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilterClause(sql, params, filter, includeNonPublic);
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count materials", ex);
        }
    }

    public List<Material> findByOwner(long ownerId, int page, int pageSize) {
        String sql = BASE_SELECT + " WHERE m.owner_id = ? AND m.availability_status <> 'REMOVED' ORDER BY m.created_at DESC LIMIT ? OFFSET ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ownerId);
            ps.setInt(2, pageSize);
            ps.setInt(3, (page - 1) * pageSize);
            List<Material> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Material m = mapRow(rs);
                    m.setImages(findImagesByMaterialId(conn, m.getId()));
                    list.add(m);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to list owner materials", ex);
        }
    }

    public long countByOwner(long ownerId) {
        String sql = "SELECT COUNT(*) FROM materials WHERE owner_id = ? AND availability_status <> 'REMOVED'";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count owner materials", ex);
        }
    }

    public MaterialImage addImage(MaterialImage img) {
        String sql = """
                INSERT INTO material_images (material_id, original_filename, stored_filename, content_type, file_size, storage_provider, is_primary, sort_order)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, img.getMaterialId());
            ps.setString(2, img.getOriginalFilename());
            ps.setString(3, img.getStoredFilename());
            ps.setString(4, img.getContentType());
            ps.setLong(5, img.getFileSize());
            ps.setString(6, img.getStorageProvider());
            ps.setBoolean(7, img.isPrimary());
            ps.setInt(8, img.getSortOrder());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    img.setId(keys.getLong(1));
                    img.setUrl("/api/files/materials/" + img.getStoredFilename());
                    img.setCreatedAt(Instant.now());
                    return img;
                }
                throw new SQLException("Failed to insert material image");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to save material image", ex);
        }
    }

    public Optional<MaterialImage> findImageById(long imageId) {
        String sql = "SELECT * FROM material_images WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapImage(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to find material image", ex);
        }
    }

    public void deleteImage(long imageId) {
        String sql = "DELETE FROM material_images WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, imageId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to delete material image", ex);
        }
    }

    private List<MaterialImage> findImagesByMaterialId(Connection conn, long materialId) throws SQLException {
        String sql = "SELECT * FROM material_images WHERE material_id = ? ORDER BY is_primary DESC, sort_order ASC, id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, materialId);
            List<MaterialImage> images = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    images.add(mapImage(rs));
                }
            }
            return images;
        }
    }

    private void appendFilterClause(StringBuilder sql, List<Object> params, MaterialFilter f, boolean includeNonPublic) {
        if (!includeNonPublic) {
            sql.append(" AND m.availability_status IN ('AVAILABLE', 'PARTIALLY_RESERVED') ");
        } else {
            sql.append(" AND m.availability_status <> 'REMOVED' ");
        }
        if (f.getSearch() != null && !f.getSearch().isBlank()) {
            sql.append(" AND (LOWER(m.title) LIKE LOWER(?) OR LOWER(m.description) LIKE LOWER(?) OR LOWER(m.city) LIKE LOWER(?) OR LOWER(c.name) LIKE LOWER(?)) ");
            String like = "%" + f.getSearch().trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (f.getCategoryId() != null) {
            sql.append(" AND m.category_id = ? ");
            params.add(f.getCategoryId());
        }
        if (f.getCity() != null && !f.getCity().isBlank()) {
            sql.append(" AND LOWER(m.city) LIKE LOWER(?) ");
            params.add("%" + f.getCity().trim() + "%");
        }
        if (f.getMinPrice() != null) {
            sql.append(" AND m.expected_price >= ? ");
            params.add(f.getMinPrice());
        }
        if (f.getMaxPrice() != null) {
            sql.append(" AND m.expected_price <= ? ");
            params.add(f.getMaxPrice());
        }
        if (f.getMinQuantity() != null) {
            sql.append(" AND m.available_quantity >= ? ");
            params.add(f.getMinQuantity());
        }
        if (f.getQuality() != null && !f.getQuality().isBlank()) {
            sql.append(" AND m.quality = ? ");
            params.add(f.getQuality().trim().toUpperCase());
        }
        if (f.getPricingType() != null && !f.getPricingType().isBlank()) {
            sql.append(" AND m.pricing_type = ? ");
            params.add(f.getPricingType().trim().toUpperCase());
        }
        if (f.getAvailabilityStatus() != null && !f.getAvailabilityStatus().isBlank()) {
            sql.append(" AND m.availability_status = ? ");
            params.add(f.getAvailabilityStatus().trim().toUpperCase());
        }
        if (Boolean.TRUE.equals(f.getFeatured())) {
            sql.append(" AND m.is_featured = TRUE ");
        }
    }

    private String resolveOrderBy(String sortBy) {
        if (sortBy == null) {
            return " ORDER BY m.created_at DESC ";
        }
        return switch (sortBy.toLowerCase()) {
            case "price_asc" -> " ORDER BY m.expected_price ASC, m.created_at DESC ";
            case "price_desc" -> " ORDER BY m.expected_price DESC, m.created_at DESC ";
            case "quantity_desc" -> " ORDER BY m.available_quantity DESC, m.created_at DESC ";
            case "oldest" -> " ORDER BY m.created_at ASC ";
            default -> " ORDER BY m.created_at DESC ";
        };
    }

    private Material mapRow(ResultSet rs) throws SQLException {
        Material m = new Material();
        m.setId(rs.getLong("id"));
        m.setOwnerId(rs.getLong("owner_id"));
        m.setOwnerName(rs.getString("owner_name"));
        m.setOwnerCity(rs.getString("owner_city"));
        m.setCategoryId(rs.getLong("category_id"));
        m.setCategoryName(rs.getString("category_name"));
        m.setTitle(rs.getString("title"));
        m.setDescription(rs.getString("description"));
        m.setQuantity(rs.getBigDecimal("quantity"));
        m.setAvailableQuantity(rs.getBigDecimal("available_quantity"));
        m.setReservedQuantity(rs.getBigDecimal("reserved_quantity"));
        m.setUnit(rs.getString("unit"));
        m.setQuality(MaterialQuality.valueOf(rs.getString("quality")));
        m.setCondition(MaterialCondition.valueOf(rs.getString("condition")));
        m.setPricingType(PricingType.valueOf(rs.getString("pricing_type")));
        m.setExpectedPrice(rs.getBigDecimal("expected_price"));
        m.setCurrency(rs.getString("currency"));
        m.setCity(rs.getString("city"));
        m.setRegion(rs.getString("region"));
        m.setCountry(rs.getString("country"));
        m.setAddressDetails(rs.getString("address_details"));
        m.setCollectionInstructions(rs.getString("collection_instructions"));
        m.setAvailabilityStatus(MaterialAvailability.valueOf(rs.getString("availability_status")));
        m.setFeatured(rs.getBoolean("is_featured"));
        m.setViewCount(rs.getLong("view_count"));
        m.setCreatedAt(getInstant(rs, "created_at"));
        m.setUpdatedAt(getInstant(rs, "updated_at"));
        return m;
    }

    private MaterialImage mapImage(ResultSet rs) throws SQLException {
        MaterialImage img = new MaterialImage();
        img.setId(rs.getLong("id"));
        img.setMaterialId(rs.getLong("material_id"));
        img.setOriginalFilename(rs.getString("original_filename"));
        img.setStoredFilename(rs.getString("stored_filename"));
        img.setContentType(rs.getString("content_type"));
        img.setFileSize(rs.getLong("file_size"));
        img.setStorageProvider(rs.getString("storage_provider"));
        img.setPrimary(rs.getBoolean("is_primary"));
        img.setSortOrder(rs.getInt("sort_order"));
        img.setUrl("/api/files/materials/" + img.getStoredFilename());
        img.setCreatedAt(getInstant(rs, "created_at"));
        return img;
    }
}
