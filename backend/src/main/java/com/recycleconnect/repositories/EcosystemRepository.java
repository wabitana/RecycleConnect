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
import java.util.Optional;

public class EcosystemRepository extends BaseRepository {
    public EcosystemRepository(DataSource dataSource) {
        super(dataSource);
    }

    // --- 1. Resource Passports ---
    public Map<String, Object> upsertPassport(long materialId, String passportCode, String originSource,
                                              String composition, String contamination, int score,
                                              boolean hazardousFree, BigDecimal co2, BigDecimal water, BigDecimal energy) {
        Optional<Map<String, Object>> existing = findPassportByMaterialId(materialId);
        if (existing.isPresent()) {
            String sql = """
                    UPDATE material_passports
                    SET origin_source = ?, composition_details = ?, contamination_level = ?,
                        deconstructability_score = ?, hazardous_free = ?, estimated_co2_saved_kg = ?,
                        estimated_water_saved_l = ?, estimated_energy_saved_kwh = ?, updated_at = CURRENT_TIMESTAMP
                    WHERE material_id = ?
                    """;
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, originSource);
                ps.setString(2, composition);
                ps.setString(3, contamination);
                ps.setInt(4, score);
                ps.setBoolean(5, hazardousFree);
                ps.setBigDecimal(6, co2);
                ps.setBigDecimal(7, water);
                ps.setBigDecimal(8, energy);
                ps.setLong(9, materialId);
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new IllegalStateException("Failed to update material passport", ex);
            }
        } else {
            String sql = """
                    INSERT INTO material_passports (
                        material_id, passport_code, origin_source, composition_details, contamination_level,
                        deconstructability_score, hazardous_free, estimated_co2_saved_kg,
                        estimated_water_saved_l, estimated_energy_saved_kwh
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, materialId);
                ps.setString(2, passportCode);
                ps.setString(3, originSource);
                ps.setString(4, composition);
                ps.setString(5, contamination);
                ps.setInt(6, score);
                ps.setBoolean(7, hazardousFree);
                ps.setBigDecimal(8, co2);
                ps.setBigDecimal(9, water);
                ps.setBigDecimal(10, energy);
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new IllegalStateException("Failed to create material passport", ex);
            }
        }
        return findPassportByMaterialId(materialId).orElseThrow();
    }

    public Optional<Map<String, Object>> findPassportByMaterialId(long materialId) {
        String sql = "SELECT * FROM material_passports WHERE material_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, materialId);
            List<Map<String, Object>> rows = mapList(ps);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load material passport", ex);
        }
    }

    // --- 2. Wanted Requests & Offers ---
    public Map<String, Object> createWantedRequest(long requesterId, Long companyId, long categoryId, String title,
                                                   String description, BigDecimal qty, String unit, BigDecimal targetPrice,
                                                   String currency, String city, String quality, String frequency) {
        String sql = """
                INSERT INTO wanted_requests (
                    requester_id, company_id, category_id, title, description, required_quantity,
                    unit, target_price, currency, city, preferred_quality, frequency, status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'OPEN')
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, requesterId);
            setLongOrNull(ps, 2, companyId);
            ps.setLong(3, categoryId);
            ps.setString(4, title);
            ps.setString(5, description);
            ps.setBigDecimal(6, qty);
            ps.setString(7, unit);
            ps.setBigDecimal(8, targetPrice);
            ps.setString(9, currency);
            ps.setString(10, city);
            ps.setString(11, quality);
            ps.setString(12, frequency);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findWantedById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("No ID returned");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create wanted request", ex);
        }
    }

    public Optional<Map<String, Object>> findWantedById(long id) {
        String sql = """
                SELECT w.*, u.full_name AS requester_name, r.name AS requester_role,
                       c.name AS category_name, comp.company_name AS company_name
                FROM wanted_requests w
                JOIN users u ON w.requester_id = u.id
                JOIN roles r ON u.role_id = r.id
                JOIN material_categories c ON w.category_id = c.id
                LEFT JOIN companies comp ON w.company_id = comp.id
                WHERE w.id = ?
                """;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            List<Map<String, Object>> rows = mapList(ps);
            if (rows.isEmpty()) return Optional.empty();
            Map<String, Object> item = rows.get(0);
            item.put("offers", listOffersByWanted(id));
            return Optional.of(item);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load wanted request", ex);
        }
    }

    public List<Map<String, Object>> listWantedRequests(String city, Long categoryId, String status) {
        StringBuilder sql = new StringBuilder("""
                SELECT w.*, u.full_name AS requester_name, r.name AS requester_role,
                       c.name AS category_name, comp.company_name AS company_name,
                       (SELECT COUNT(*) FROM wanted_offers wo WHERE wo.wanted_request_id = w.id) AS offer_count
                FROM wanted_requests w
                JOIN users u ON w.requester_id = u.id
                JOIN roles r ON u.role_id = r.id
                JOIN material_categories c ON w.category_id = c.id
                LEFT JOIN companies comp ON w.company_id = comp.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (city != null && !city.isBlank()) {
            sql.append(" AND LOWER(w.city) LIKE LOWER(?) ");
            params.add("%" + city.trim() + "%");
        }
        if (categoryId != null) {
            sql.append(" AND w.category_id = ? ");
            params.add(categoryId);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND w.status = ? ");
            params.add(status.trim().toUpperCase());
        }
        sql.append(" ORDER BY w.created_at DESC LIMIT 100");
        return executeQuery(sql.toString(), params);
    }

    public void updateWantedStatus(long id, String status) {
        executeUpdate("UPDATE wanted_requests SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", List.of(status, id));
    }

    public Map<String, Object> createWantedOffer(long wantedId, long ownerId, Long materialId,
                                                 BigDecimal qty, BigDecimal unitPrice, String currency, String message) {
        String sql = """
                INSERT INTO wanted_offers (wanted_request_id, owner_id, material_id, offered_quantity, unit_price, currency, message, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING')
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, wantedId);
            ps.setLong(2, ownerId);
            setLongOrNull(ps, 3, materialId);
            ps.setBigDecimal(4, qty);
            ps.setBigDecimal(5, unitPrice);
            ps.setString(6, currency);
            ps.setString(7, message);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findOfferById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("No offer ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create offer", ex);
        }
    }

    public Optional<Map<String, Object>> findOfferById(long offerId) {
        List<Map<String, Object>> rows = executeQuery("""
                SELECT wo.*, u.full_name AS owner_name, w.requester_id AS wanted_requester_id, w.title AS wanted_title
                FROM wanted_offers wo
                JOIN users u ON wo.owner_id = u.id
                JOIN wanted_requests w ON wo.wanted_request_id = w.id
                WHERE wo.id = ?
                """, List.of(offerId));
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public List<Map<String, Object>> listOffersByWanted(long wantedId) {
        return executeQuery("""
                SELECT wo.*, u.full_name AS owner_name, u.city AS owner_city
                FROM wanted_offers wo
                JOIN users u ON wo.owner_id = u.id
                WHERE wo.wanted_request_id = ?
                ORDER BY wo.created_at DESC
                """, List.of(wantedId));
    }

    public void updateOfferStatus(long offerId, String status) {
        executeUpdate("UPDATE wanted_offers SET status = ? WHERE id = ?", List.of(status, offerId));
    }

    // --- 3. Watchlist & Saved Searches ---
    public void saveMaterial(long userId, long materialId) {
        String checkSql = "SELECT 1 FROM saved_materials WHERE user_id = ? AND material_id = ?";
        if (executeQuery(checkSql, List.of(userId, materialId)).isEmpty()) {
            executeUpdate("INSERT INTO saved_materials (user_id, material_id) VALUES (?, ?)", List.of(userId, materialId));
        }
    }

    public void unsaveMaterial(long userId, long materialId) {
        executeUpdate("DELETE FROM saved_materials WHERE user_id = ? AND material_id = ?", List.of(userId, materialId));
    }

    public List<Map<String, Object>> listSavedMaterials(long userId) {
        return executeQuery("""
                SELECT sm.id AS saved_id, sm.created_at AS saved_at, m.id, m.title, m.city,
                       m.available_quantity, m.unit, m.expected_price, m.currency, m.pricing_type,
                       m.availability_status, c.name AS category_name
                FROM saved_materials sm
                JOIN materials m ON sm.material_id = m.id
                JOIN material_categories c ON m.category_id = c.id
                WHERE sm.user_id = ? AND m.availability_status <> 'REMOVED'
                ORDER BY sm.created_at DESC
                """, List.of(userId));
    }

    public Map<String, Object> createSavedSearch(long userId, String name, String keyword, Long categoryId,
                                                 String city, BigDecimal minQty, BigDecimal maxPrice) {
        String sql = """
                INSERT INTO saved_searches (user_id, name, keyword, category_id, city, min_quantity, max_price, notify_enabled)
                VALUES (?, ?, ?, ?, ?, ?, ?, TRUE)
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, name);
            ps.setString(3, keyword);
            setLongOrNull(ps, 4, categoryId);
            ps.setString(5, city);
            ps.setBigDecimal(6, minQty);
            ps.setBigDecimal(7, maxPrice);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    return executeQuery("SELECT * FROM saved_searches WHERE id = ?", List.of(id)).get(0);
                }
                throw new SQLException("No ID returned");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create saved search", ex);
        }
    }

    public List<Map<String, Object>> listSavedSearches(long userId) {
        return executeQuery("""
                SELECT ss.*, c.name AS category_name
                FROM saved_searches ss
                LEFT JOIN material_categories c ON ss.category_id = c.id
                WHERE ss.user_id = ?
                ORDER BY ss.created_at DESC
                """, List.of(userId));
    }

    public void deleteSavedSearch(long id, long userId) {
        executeUpdate("DELETE FROM saved_searches WHERE id = ? AND user_id = ?", List.of(id, userId));
    }

    // --- 4. Commodity Spot Price Benchmarks ---
    public List<Map<String, Object>> listPriceBenchmarks() {
        return executeQuery("""
                SELECT pb.*, c.name AS category_name
                FROM price_benchmarks pb
                JOIN material_categories c ON pb.category_id = c.id
                ORDER BY c.id ASC, pb.city ASC
                """, List.of());
    }

    public Map<String, Object> upsertPriceBenchmark(long categoryId, String city, String grade,
                                                    BigDecimal minPrice, BigDecimal avgPrice, BigDecimal maxPrice,
                                                    String currency, String trend) {
        List<Map<String, Object>> existing = executeQuery(
                "SELECT id FROM price_benchmarks WHERE category_id = ? AND city = ? AND grade = ?",
                List.of(categoryId, city, grade));
        if (existing.isEmpty()) {
            executeUpdate("""
                    INSERT INTO price_benchmarks (category_id, city, grade, min_price, avg_price, max_price, currency, trend)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, List.of(categoryId, city, grade, minPrice, avgPrice, maxPrice, currency, trend));
        } else {
            executeUpdate("""
                    UPDATE price_benchmarks
                    SET min_price = ?, avg_price = ?, max_price = ?, currency = ?, trend = ?, updated_at = CURRENT_TIMESTAMP
                    WHERE category_id = ? AND city = ? AND grade = ?
                    """, List.of(minPrice, avgPrice, maxPrice, currency, trend, categoryId, city, grade));
        }
        return executeQuery("""
                SELECT pb.*, c.name AS category_name
                FROM price_benchmarks pb JOIN material_categories c ON pb.category_id = c.id
                WHERE pb.category_id = ? AND pb.city = ? AND pb.grade = ?
                """, List.of(categoryId, city, grade)).get(0);
    }

    // --- 5. Company Branches & Fleet Vehicles ---
    public Map<String, Object> createBranch(long companyId, String name, String city, String address, String phone,
                                            BigDecimal capacityTons, String hours) {
        String sql = """
                INSERT INTO company_branches (company_id, branch_name, city, address, phone, intake_capacity_tons, operating_hours)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, companyId);
            ps.setString(2, name);
            ps.setString(3, city);
            ps.setString(4, address);
            ps.setString(5, phone);
            ps.setBigDecimal(6, capacityTons);
            ps.setString(7, hours);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return executeQuery("SELECT * FROM company_branches WHERE id = ?", List.of(keys.getLong(1))).get(0);
                }
                throw new SQLException("No branch ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create branch", ex);
        }
    }

    public List<Map<String, Object>> listBranches(long companyId) {
        return executeQuery("SELECT * FROM company_branches WHERE company_id = ? ORDER BY created_at DESC", List.of(companyId));
    }

    public Map<String, Object> createFleetVehicle(long companyId, String name, String plate, String type,
                                                  BigDecimal capacityKg, String driverName, String driverPhone) {
        String sql = """
                INSERT INTO company_fleet_vehicles (company_id, vehicle_name, plate_number, vehicle_type, capacity_kg, driver_name, driver_phone, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'AVAILABLE')
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, companyId);
            ps.setString(2, name);
            ps.setString(3, plate);
            ps.setString(4, type);
            ps.setBigDecimal(5, capacityKg);
            ps.setString(6, driverName);
            ps.setString(7, driverPhone);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return executeQuery("SELECT * FROM company_fleet_vehicles WHERE id = ?", List.of(keys.getLong(1))).get(0);
                }
                throw new SQLException("No vehicle ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to add fleet vehicle", ex);
        }
    }

    public List<Map<String, Object>> listFleetVehicles(long companyId) {
        return executeQuery("SELECT * FROM company_fleet_vehicles WHERE company_id = ? ORDER BY created_at DESC", List.of(companyId));
    }

    public Optional<Map<String, Object>> findVehicleById(long vehicleId) {
        List<Map<String, Object>> rows = executeQuery("SELECT * FROM company_fleet_vehicles WHERE id = ?", List.of(vehicleId));
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public void updateVehicleStatus(long vehicleId, String status) {
        executeUpdate("UPDATE company_fleet_vehicles SET status = ? WHERE id = ?", List.of(status, vehicleId));
    }

    // --- 6. Recurring Pickup Schedules ---
    public Map<String, Object> createSchedule(long ownerId, Long collectorId, Long companyId, Long categoryId,
                                              String title, String frequency, String preferredDay, String timeWindow,
                                              String city, String address, BigDecimal qty, String unit, int routeOrder) {
        String sql = """
                INSERT INTO pickup_schedules (
                    owner_id, collector_id, company_id, category_id, title, frequency, preferred_day,
                    time_window, city, address, estimated_quantity, unit, route_order, status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, ownerId);
            setLongOrNull(ps, 2, collectorId);
            setLongOrNull(ps, 3, companyId);
            ps.setLong(4, categoryId);
            ps.setString(5, title);
            ps.setString(6, frequency);
            ps.setString(7, preferredDay);
            ps.setString(8, timeWindow);
            ps.setString(9, city);
            ps.setString(10, address);
            ps.setBigDecimal(11, qty);
            ps.setString(12, unit);
            ps.setInt(13, routeOrder);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findScheduleById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("No schedule ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create schedule", ex);
        }
    }

    public Optional<Map<String, Object>> findScheduleById(long id) {
        List<Map<String, Object>> rows = executeQuery("""
                SELECT ps.*, c.name AS category_name, o.full_name AS owner_name,
                       col.full_name AS collector_name, v.vehicle_name AS vehicle_name, v.driver_name AS driver_name
                FROM pickup_schedules ps
                JOIN material_categories c ON ps.category_id = c.id
                JOIN users o ON ps.owner_id = o.id
                LEFT JOIN users col ON ps.collector_id = col.id
                LEFT JOIN company_fleet_vehicles v ON ps.vehicle_id = v.id
                WHERE ps.id = ?
                """, List.of(id));
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public List<Map<String, Object>> listSchedulesForUser(long userId, Long companyId) {
        return executeQuery("""
                SELECT ps.*, c.name AS category_name, o.full_name AS owner_name,
                       col.full_name AS collector_name, v.vehicle_name AS vehicle_name, v.driver_name AS driver_name
                FROM pickup_schedules ps
                JOIN material_categories c ON ps.category_id = c.id
                JOIN users o ON ps.owner_id = o.id
                LEFT JOIN users col ON ps.collector_id = col.id
                LEFT JOIN company_fleet_vehicles v ON ps.vehicle_id = v.id
                WHERE ps.owner_id = ? OR ps.collector_id = ? OR (? IS NOT NULL AND ps.company_id = ?)
                ORDER BY ps.route_order ASC, ps.created_at DESC
                """, java.util.Arrays.asList(userId, userId, companyId, companyId));
    }

    public List<Map<String, Object>> listAllSchedules() {
        return executeQuery("""
                SELECT ps.*, c.name AS category_name, o.full_name AS owner_name
                FROM pickup_schedules ps
                JOIN material_categories c ON ps.category_id = c.id
                JOIN users o ON ps.owner_id = o.id
                ORDER BY ps.created_at DESC LIMIT 100
                """, List.of());
    }

    public void updateScheduleStatus(long id, String status) {
        executeUpdate("UPDATE pickup_schedules SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", List.of(status, id));
    }

    public void assignScheduleDispatch(long id, Long collectorId, Long companyId, Long vehicleId) {
        executeUpdate("""
                UPDATE pickup_schedules
                SET collector_id = COALESCE(?, collector_id),
                    company_id = COALESCE(?, company_id),
                    vehicle_id = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, java.util.Arrays.asList(collectorId, companyId, vehicleId, id));
    }

    // --- 7. Digital E-Manifests & Weighbridge ---
    public void createManifestInTx(Connection conn, long requestId, String manifestNumber, String handoffCode) throws SQLException {
        try (PreparedStatement check = conn.prepareStatement("SELECT 1 FROM collection_manifests WHERE request_id = ?")) {
            check.setLong(1, requestId);
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) return;
            }
        }
        String sql = """
                INSERT INTO collection_manifests (request_id, manifest_number, handoff_code, status)
                VALUES (?, ?, ?, 'ISSUED')
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requestId);
            ps.setString(2, manifestNumber);
            ps.setString(3, handoffCode);
            ps.executeUpdate();
        }
    }

    public Optional<Map<String, Object>> findManifestByRequestId(long requestId) {
        List<Map<String, Object>> rows = executeQuery("""
                SELECT cm.*, r.material_id, m.title AS material_title, m.owner_id,
                       r.requester_id, r.company_id, r.requested_quantity, m.unit,
                       o.full_name AS owner_name, req.full_name AS requester_name
                FROM collection_manifests cm
                JOIN material_requests r ON cm.request_id = r.id
                JOIN materials m ON r.material_id = m.id
                JOIN users o ON m.owner_id = o.id
                JOIN users req ON r.requester_id = req.id
                WHERE cm.request_id = ?
                """, List.of(requestId));
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public List<Map<String, Object>> listManifestsForUser(long userId) {
        return executeQuery("""
                SELECT cm.*, r.material_id, m.title AS material_title, m.owner_id,
                       r.requester_id, r.company_id, r.requested_quantity, m.unit,
                       o.full_name AS owner_name, req.full_name AS requester_name
                FROM collection_manifests cm
                JOIN material_requests r ON cm.request_id = r.id
                JOIN materials m ON r.material_id = m.id
                JOIN users o ON m.owner_id = o.id
                JOIN users req ON r.requester_id = req.id
                WHERE m.owner_id = ? OR r.requester_id = ?
                ORDER BY cm.created_at DESC
                """, List.of(userId, userId));
    }

    public List<Map<String, Object>> listAllManifests() {
        return executeQuery("""
                SELECT cm.*, r.material_id, m.title AS material_title, m.owner_id,
                       r.requester_id, r.requested_quantity, m.unit,
                       o.full_name AS owner_name, req.full_name AS requester_name
                FROM collection_manifests cm
                JOIN material_requests r ON cm.request_id = r.id
                JOIN materials m ON r.material_id = m.id
                JOIN users o ON m.owner_id = o.id
                JOIN users req ON r.requester_id = req.id
                ORDER BY cm.created_at DESC LIMIT 100
                """, List.of());
    }

    public void updateManifestOwnerSignoff(long requestId, String notes) {
        executeUpdate("""
                UPDATE collection_manifests
                SET owner_signed_at = CURRENT_TIMESTAMP,
                    inspection_notes = COALESCE(?, inspection_notes),
                    updated_at = CURRENT_TIMESTAMP
                WHERE request_id = ?
                """, java.util.Arrays.asList(notes, requestId));
    }

    public void updateManifestCollectorHandoff(long requestId, Long vehicleId, String driverName,
                                               String coords, boolean safetyPassed, String notes) {
        executeUpdate("""
                UPDATE collection_manifests
                SET vehicle_id = COALESCE(?, vehicle_id),
                    driver_name = COALESCE(?, driver_name),
                    pickup_coordinates = ?,
                    safety_checklist_passed = ?,
                    inspection_notes = COALESCE(?, inspection_notes),
                    collector_signed_at = CURRENT_TIMESTAMP,
                    status = CASE WHEN status = 'ISSUED' THEN 'IN_TRANSIT' ELSE status END,
                    updated_at = CURRENT_TIMESTAMP
                WHERE request_id = ?
                """, java.util.Arrays.asList(vehicleId, driverName, coords, safetyPassed, notes, requestId));
    }

    public void updateManifestWeighbridge(long requestId, BigDecimal gross, BigDecimal tare, BigDecimal net,
                                          BigDecimal contaminationPct, String grade, String notes, String status) {
        executeUpdate("""
                UPDATE collection_manifests
                SET gross_weight_kg = ?, tare_weight_kg = ?, net_weight_kg = ?,
                    contamination_percent = ?, inspection_grade = ?, inspection_notes = COALESCE(?, inspection_notes),
                    facility_weighed_at = CURRENT_TIMESTAMP, status = ?, updated_at = CURRENT_TIMESTAMP
                WHERE request_id = ?
                """, java.util.Arrays.asList(gross, tare, net, contaminationPct, grade, notes, status, requestId));
    }

    public void updateManifestStatus(long requestId, String status, String notes) {
        executeUpdate("""
                UPDATE collection_manifests
                SET status = ?, inspection_notes = COALESCE(?, inspection_notes), updated_at = CURRENT_TIMESTAMP
                WHERE request_id = ?
                """, java.util.Arrays.asList(status, notes, requestId));
    }

    // --- 8. Counter-Offer Negotiations ---
    public Map<String, Object> createCounterOffer(long requestId, long proposerId, BigDecimal price, BigDecimal qty, String note) {
        String sql = "INSERT INTO counter_offers (request_id, proposer_id, proposed_price, proposed_quantity, note, status) VALUES (?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, requestId);
            ps.setLong(2, proposerId);
            ps.setBigDecimal(3, price);
            ps.setBigDecimal(4, qty);
            ps.setString(5, note);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findCounterOfferById(keys.getLong(1)).orElseThrow();
                }
                throw new SQLException("No ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create counter offer", ex);
        }
    }

    public Optional<Map<String, Object>> findCounterOfferById(long id) {
        List<Map<String, Object>> rows = executeQuery("""
                SELECT co.*, u.full_name AS proposer_name
                FROM counter_offers co JOIN users u ON co.proposer_id = u.id WHERE co.id = ?
                """, List.of(id));
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public List<Map<String, Object>> listCounterOffers(long requestId) {
        return executeQuery("""
                SELECT co.*, u.full_name AS proposer_name
                FROM counter_offers co JOIN users u ON co.proposer_id = u.id
                WHERE co.request_id = ? ORDER BY co.created_at DESC
                """, List.of(requestId));
    }

    public void respondCounterOffer(long offerId, String status) {
        executeUpdate("UPDATE counter_offers SET status = ? WHERE id = ?", List.of(status, offerId));
    }

    // --- 9. ESG Impact Certificates & Eco-Points ---
    public void issueImpactCertificateInTx(Connection conn, long userId, long txId, String certCode, String category,
                                           BigDecimal divertedKg, BigDecimal co2, BigDecimal water,
                                           BigDecimal energy, BigDecimal credits) throws SQLException {
        String sql = """
                INSERT INTO impact_certificates (
                    user_id, transaction_id, certificate_code, material_category,
                    diverted_kg, co2_saved_kg, water_saved_l, energy_saved_kwh, carbon_credits_earned
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, txId);
            ps.setString(3, certCode);
            ps.setString(4, category);
            ps.setBigDecimal(5, divertedKg);
            ps.setBigDecimal(6, co2);
            ps.setBigDecimal(7, water);
            ps.setBigDecimal(8, energy);
            ps.setBigDecimal(9, credits);
            ps.executeUpdate();
        }
    }

    public void awardEcoPointsInTx(Connection conn, long userId, int points, String actionType, String description, Long refId) throws SQLException {
        String sql = "INSERT INTO eco_reward_ledger (user_id, points, action_type, description, reference_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, points);
            ps.setString(3, actionType);
            ps.setString(4, description);
            setLongOrNull(ps, 5, refId);
            ps.executeUpdate();
        }
    }

    public List<Map<String, Object>> listImpactCertificatesByUser(long userId) {
        return executeQuery("SELECT * FROM impact_certificates WHERE user_id = ? ORDER BY issued_at DESC", List.of(userId));
    }

    public List<Map<String, Object>> listAllImpactCertificates() {
        return executeQuery("""
                SELECT ic.*, u.full_name AS user_name, u.email AS user_email
                FROM impact_certificates ic JOIN users u ON ic.user_id = u.id
                ORDER BY ic.issued_at DESC LIMIT 100
                """, List.of());
    }

    public Map<String, Object> getImpactSummary(long userId) {
        List<Map<String, Object>> rows = executeQuery("""
                SELECT COUNT(*) AS certificate_count,
                       COALESCE(SUM(diverted_kg), 0) AS total_diverted_kg,
                       COALESCE(SUM(co2_saved_kg), 0) AS total_co2_saved_kg,
                       COALESCE(SUM(water_saved_l), 0) AS total_water_saved_l,
                       COALESCE(SUM(energy_saved_kwh), 0) AS total_energy_saved_kwh,
                       COALESCE(SUM(carbon_credits_earned), 0) AS total_carbon_credits
                FROM impact_certificates WHERE user_id = ?
                """, List.of(userId));
        Map<String, Object> summary = rows.get(0);
        List<Map<String, Object>> pts = executeQuery("SELECT COALESCE(SUM(points), 0) AS eco_points FROM eco_reward_ledger WHERE user_id = ?", List.of(userId));
        summary.put("eco_points", pts.get(0).get("eco_points"));
        return summary;
    }

    public List<Map<String, Object>> listEcoLedger(long userId) {
        return executeQuery("SELECT * FROM eco_reward_ledger WHERE user_id = ? ORDER BY created_at DESC LIMIT 50", List.of(userId));
    }

    public List<Map<String, Object>> getSustainabilityLeaderboard() {
        return executeQuery("""
                SELECT u.id, u.full_name, u.city, r.name AS role,
                       COALESCE(SUM(ic.diverted_kg), 0) AS diverted_kg,
                       COALESCE(SUM(ic.co2_saved_kg), 0) AS co2_saved_kg,
                       COALESCE((SELECT SUM(points) FROM eco_reward_ledger erl WHERE erl.user_id = u.id), 0) AS eco_points
                FROM users u
                JOIN roles r ON u.role_id = r.id
                LEFT JOIN impact_certificates ic ON ic.user_id = u.id
                WHERE u.account_status = 'ACTIVE' AND r.name <> 'ADMIN'
                GROUP BY u.id, u.full_name, u.city, r.name
                ORDER BY eco_points DESC, diverted_kg DESC
                LIMIT 15
                """, List.of());
    }

    // --- 10. Reviews & Trust Scores ---
    public Map<String, Object> createReview(long txId, long reviewerId, long revieweeId, int rating, String comment) {
        String sql = "INSERT INTO reviews (transaction_id, reviewer_id, reviewee_id, rating, comment) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, txId);
            ps.setLong(2, reviewerId);
            ps.setLong(3, revieweeId);
            ps.setInt(4, rating);
            ps.setString(5, comment);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return executeQuery("SELECT * FROM reviews WHERE id = ?", List.of(keys.getLong(1))).get(0);
                }
                throw new SQLException("No review ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create review", ex);
        }
    }

    public List<Map<String, Object>> listReviewsForUser(long userId) {
        return executeQuery("""
                SELECT rev.*, u.full_name AS reviewer_name
                FROM reviews rev JOIN users u ON rev.reviewer_id = u.id
                WHERE rev.reviewee_id = ? ORDER BY rev.created_at DESC
                """, List.of(userId));
    }

    public Map<String, Object> getUserRatingSummary(long userId) {
        return executeQuery("""
                SELECT COUNT(*) AS review_count, COALESCE(ROUND(AVG(rating), 2), 0) AS average_rating
                FROM reviews WHERE reviewee_id = ?
                """, List.of(userId)).get(0);
    }

    public List<Map<String, Object>> listAllReviews() {
        return executeQuery("""
                SELECT rev.*, r1.full_name AS reviewer_name, r2.full_name AS reviewee_name
                FROM reviews rev
                JOIN users r1 ON rev.reviewer_id = r1.id
                JOIN users r2 ON rev.reviewee_id = r2.id
                ORDER BY rev.created_at DESC LIMIT 100
                """, List.of());
    }

    public void deleteReview(long id) {
        executeUpdate("DELETE FROM reviews WHERE id = ?", List.of(id));
    }

    // --- 11. Webhooks & Support Tickets ---
    public Map<String, Object> createWebhook(long userId, Long companyId, String targetUrl, String eventType, String secretHint) {
        String sql = "INSERT INTO api_webhooks (user_id, company_id, target_url, event_type, secret_hint, is_active) VALUES (?, ?, ?, ?, ?, TRUE)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            setLongOrNull(ps, 2, companyId);
            ps.setString(3, targetUrl);
            ps.setString(4, eventType);
            ps.setString(5, secretHint);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return executeQuery("SELECT * FROM api_webhooks WHERE id = ?", List.of(keys.getLong(1))).get(0);
                }
                throw new SQLException("No webhook ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create webhook", ex);
        }
    }

    public List<Map<String, Object>> listWebhooksByUser(long userId) {
        return executeQuery("SELECT * FROM api_webhooks WHERE user_id = ? ORDER BY created_at DESC", List.of(userId));
    }

    public List<Map<String, Object>> listAllWebhooks() {
        return executeQuery("""
                SELECT w.*, u.email AS user_email FROM api_webhooks w JOIN users u ON w.user_id = u.id ORDER BY w.created_at DESC
                """, List.of());
    }

    public void toggleWebhook(long id, long userId) {
        executeUpdate("UPDATE api_webhooks SET is_active = NOT is_active WHERE id = ? AND user_id = ?", List.of(id, userId));
    }

    public Map<String, Object> createTicket(long userId, String subject, String category, String priority, String description) {
        String sql = "INSERT INTO support_tickets (user_id, subject, category, priority, description, status) VALUES (?, ?, ?, ?, ?, 'OPEN')";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, subject);
            ps.setString(3, category);
            ps.setString(4, priority);
            ps.setString(5, description);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return executeQuery("SELECT * FROM support_tickets WHERE id = ?", List.of(keys.getLong(1))).get(0);
                }
                throw new SQLException("No ticket ID");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create support ticket", ex);
        }
    }

    public List<Map<String, Object>> listTicketsByUser(long userId) {
        return executeQuery("SELECT * FROM support_tickets WHERE user_id = ? ORDER BY created_at DESC", List.of(userId));
    }

    public List<Map<String, Object>> listAllTickets() {
        return executeQuery("""
                SELECT t.*, u.full_name AS user_name, u.email AS user_email
                FROM support_tickets t JOIN users u ON t.user_id = u.id
                ORDER BY t.created_at DESC LIMIT 100
                """, List.of());
    }

    public Map<String, Object> replyTicket(long id, String status, String reply, long adminId) {
        executeUpdate("""
                UPDATE support_tickets
                SET status = ?, admin_reply = ?, resolved_by = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, java.util.Arrays.asList(status, reply, adminId, id));
        return executeQuery("SELECT * FROM support_tickets WHERE id = ?", List.of(id)).get(0);
    }

    // --- 12. Smart Matching & Featured Toggle ---
    public List<Map<String, Object>> findCandidateMaterialsForMatching(Long categoryId, String city) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.id, m.title, m.category_id, c.name AS category_name, m.city,
                       m.available_quantity, m.unit, m.quality, m.expected_price, m.currency, m.pricing_type,
                       u.full_name AS owner_name
                FROM materials m
                JOIN material_categories c ON m.category_id = c.id
                JOIN users u ON m.owner_id = u.id
                WHERE m.availability_status IN ('AVAILABLE', 'PARTIALLY_RESERVED')
                """);
        List<Object> params = new ArrayList<>();
        if (categoryId != null) {
            sql.append(" AND m.category_id = ? ");
            params.add(categoryId);
        }
        if (city != null && !city.isBlank()) {
            sql.append(" AND LOWER(m.city) LIKE LOWER(?) ");
            params.add("%" + city.trim() + "%");
        }
        sql.append(" ORDER BY m.created_at DESC LIMIT 25");
        return executeQuery(sql.toString(), params);
    }

    public void setMaterialFeatured(long materialId, boolean featured) {
        executeUpdate("UPDATE materials SET is_featured = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", List.of(featured, materialId));
    }

    public Map<String, Object> getTransactionById(long txId) {
        List<Map<String, Object>> rows = executeQuery("""
                SELECT t.*, c.name AS category_name
                FROM transactions t
                JOIN materials m ON t.material_id = m.id
                JOIN material_categories c ON m.category_id = c.id
                WHERE t.id = ?
                """, List.of(txId));
        return rows.isEmpty() ? null : rows.get(0);
    }

    public long getCompletedTransactionIdByRequest(Connection conn, long requestId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM transactions WHERE request_id = ?")) {
            ps.setLong(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("id") : 0L;
            }
        }
    }

    // --- Shared JDBC Helpers ---
    private List<Map<String, Object>> executeQuery(String sql, List<Object> params) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            return mapList(ps);
        } catch (SQLException ex) {
            throw new IllegalStateException("Ecosystem query failed: " + ex.getMessage(), ex);
        }
    }

    private void executeUpdate(String sql, List<Object> params) {
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Ecosystem update failed: " + ex.getMessage(), ex);
        }
    }

    private List<Map<String, Object>> mapList(PreparedStatement ps) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            var meta = rs.getMetaData();
            int cols = meta.getColumnCount();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= cols; i++) {
                    row.put(meta.getColumnLabel(i), rs.getObject(i));
                }
                list.add(row);
            }
        }
        return list;
    }
}
