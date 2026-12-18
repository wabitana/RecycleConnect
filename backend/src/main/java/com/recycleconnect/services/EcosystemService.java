package com.recycleconnect.services;

import com.recycleconnect.config.AppConfig;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.ConflictException;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Company;
import com.recycleconnect.models.Material;
import com.recycleconnect.models.MaterialRequest;
import com.recycleconnect.models.User;
import com.recycleconnect.repositories.AuditLogRepository;
import com.recycleconnect.repositories.CompanyRepository;
import com.recycleconnect.repositories.ContactAndEmailRepository;
import com.recycleconnect.repositories.EcosystemRepository;
import com.recycleconnect.repositories.MaterialRepository;
import com.recycleconnect.repositories.MaterialRequestRepository;
import com.recycleconnect.validators.InputValidator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EcosystemService {
    private final EcosystemRepository ecoRepo;
    private final MaterialRepository materialRepo;
    private final MaterialRequestRepository requestRepo;
    private final CompanyRepository companyRepo;
    private final NotificationService notificationService;
    private final AuditLogRepository auditLogRepo;
    private EmailService emailService;
    private ContactAndEmailRepository contactRepo;
    private AppConfig appConfig;

    public EcosystemService(EcosystemRepository ecoRepo, MaterialRepository materialRepo,
                            MaterialRequestRepository requestRepo, CompanyRepository companyRepo,
                            NotificationService notificationService, AuditLogRepository auditLogRepo) {
        this.ecoRepo = ecoRepo;
        this.materialRepo = materialRepo;
        this.requestRepo = requestRepo;
        this.companyRepo = companyRepo;
        this.notificationService = notificationService;
        this.auditLogRepo = auditLogRepo;
    }

    public void setEmailDependencies(EmailService emailService, ContactAndEmailRepository contactRepo, AppConfig appConfig) {
        this.emailService = emailService;
        this.contactRepo = contactRepo;
        this.appConfig = appConfig;
    }

    // --- Environmental Impact Calculator (Category-Aware) ---
    public ImpactMetrics estimateEnvironmentalImpact(String categoryName, BigDecimal quantityKg) {
        BigDecimal qty = quantityKg != null ? quantityKg : BigDecimal.ZERO;
        String cat = categoryName != null ? categoryName.toLowerCase() : "";
        double co2Factor = 1.5;
        double waterFactor = 22.0;
        double energyFactor = 3.8;

        if (cat.contains("plastic")) {
            co2Factor = 1.85; waterFactor = 38.0; energyFactor = 5.6;
        } else if (cat.contains("metal")) {
            co2Factor = 8.40; waterFactor = 54.0; energyFactor = 14.2;
        } else if (cat.contains("paper")) {
            co2Factor = 1.15; waterFactor = 26.5; energyFactor = 4.1;
        } else if (cat.contains("electronic")) {
            co2Factor = 4.20; waterFactor = 45.0; energyFactor = 9.5;
        } else if (cat.contains("glass")) {
            co2Factor = 0.35; waterFactor = 8.5; energyFactor = 1.2;
        } else if (cat.contains("textile")) {
            co2Factor = 3.10; waterFactor = 120.0; energyFactor = 6.2;
        } else if (cat.contains("rubber")) {
            co2Factor = 1.45; waterFactor = 18.0; energyFactor = 3.4;
        }

        BigDecimal co2 = qty.multiply(BigDecimal.valueOf(co2Factor)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal water = qty.multiply(BigDecimal.valueOf(waterFactor)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal energy = qty.multiply(BigDecimal.valueOf(energyFactor)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal credits = co2.divide(BigDecimal.valueOf(1000), 4, RoundingMode.HALF_UP);
        return new ImpactMetrics(co2, water, energy, credits);
    }

    public record ImpactMetrics(BigDecimal co2Kg, BigDecimal waterL, BigDecimal energyKwh, BigDecimal carbonCredits) {
    }

    // --- 1. Digital Resource Passports ---
    public Map<String, Object> getPassport(long materialId) {
        Material m = materialRepo.findById(materialId).orElseThrow(() -> new NotFoundException("Material not found"));
        return ecoRepo.findPassportByMaterialId(materialId).orElseGet(() -> {
            ImpactMetrics est = estimateEnvironmentalImpact(m.getCategoryName(), m.getQuantity());
            Map<String, Object> preview = new LinkedHashMap<>();
            preview.put("material_id", m.getId());
            preview.put("passport_code", "RP-PREVIEW-" + m.getId());
            preview.put("origin_source", m.getCity() + " Registered Supplier");
            preview.put("composition_details", m.getCategoryName() + " (" + m.getCondition() + ")");
            preview.put("contamination_level", "LOW");
            preview.put("deconstructability_score", 82);
            preview.put("hazardous_free", true);
            preview.put("estimated_co2_saved_kg", est.co2Kg());
            preview.put("estimated_water_saved_l", est.waterL());
            preview.put("estimated_energy_saved_kwh", est.energyKwh());
            preview.put("is_preview", true);
            return preview;
        });
    }

    public Map<String, Object> upsertPassport(long materialId, long actorId, UserRole role, Map<String, Object> body) {
        Material m = materialRepo.findById(materialId).orElseThrow(() -> new NotFoundException("Material not found"));
        if (!m.getOwnerId().equals(actorId) && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only the material owner can manage this Resource Passport");
        }
        String origin = stringVal(body.get("originSource"), m.getCity() + " Commercial/Household Stream");
        String composition = stringVal(body.get("compositionDetails"), m.getCategoryName() + " — " + m.getCondition());
        String contamination = stringVal(body.get("contaminationLevel"), "LOW").toUpperCase();
        int score = body.get("deconstructabilityScore") instanceof Number n ? Math.min(100, Math.max(0, n.intValue())) : 85;
        boolean hazardousFree = !(body.get("hazardousFree") instanceof Boolean b) || b;

        ImpactMetrics est = estimateEnvironmentalImpact(m.getCategoryName(), m.getQuantity());
        String code = "RP-" + m.getId() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return ecoRepo.upsertPassport(materialId, code, origin, composition, contamination, score, hazardousFree,
                est.co2Kg(), est.waterL(), est.energyKwh());
    }

    // --- 2. Wanted Requests & Offers ---
    public List<Map<String, Object>> listWanted(String city, Long categoryId, String status) {
        return ecoRepo.listWantedRequests(city, categoryId, status);
    }

    public Map<String, Object> createWanted(long userId, UserRole role, Map<String, Object> body) {
        if (role != UserRole.INDIVIDUAL_COLLECTOR && role != UserRole.RECYCLING_COMPANY && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only collectors or verified companies can publish wanted material requests");
        }
        Long companyId = null;
        if (role == UserRole.RECYCLING_COMPANY) {
            Company c = companyRepo.findByUserId(userId).orElseThrow(() -> new NotFoundException("Company not found"));
            if (c.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new ForbiddenException("Your recycling company must be verified to publish wanted tenders");
            }
            companyId = c.getId();
        }
        Long categoryId = body.get("categoryId") instanceof Number n ? n.longValue() : null;
        if (categoryId == null) throw new BadRequestException("categoryId is required");
        String title = stringVal(body.get("title"), "");
        String desc = stringVal(body.get("description"), "");
        String city = stringVal(body.get("city"), "");
        if (title.isBlank() || desc.isBlank() || city.isBlank()) {
            throw new BadRequestException("Title, description, and city are required");
        }
        BigDecimal qty = body.get("requiredQuantity") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        if (qty.compareTo(BigDecimal.ZERO) <= 0) throw new BadRequestException("Required quantity must be > 0");
        BigDecimal price = body.get("targetPrice") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        String unit = stringVal(body.get("unit"), "kg");
        String currency = InputValidator.normalizeCurrency(stringVal(body.get("currency"), "ETB"));
        String quality = stringVal(body.get("preferredQuality"), "MEDIUM").toUpperCase();
        String frequency = stringVal(body.get("frequency"), "ONE_TIME").toUpperCase();

        return ecoRepo.createWantedRequest(userId, companyId, categoryId, title, desc, qty, unit, price, currency, city, quality, frequency);
    }

    public Map<String, Object> submitOfferToWanted(long wantedId, long ownerId, UserRole role, Map<String, Object> body) {
        if (role != UserRole.MATERIAL_OWNER && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only material owners can respond with supply offers");
        }
        var wanted = ecoRepo.findWantedById(wantedId).orElseThrow(() -> new NotFoundException("Wanted request not found"));
        if (!"OPEN".equals(wanted.get("status"))) {
            throw new ConflictException("Wanted request is no longer OPEN");
        }
        Long materialId = body.get("materialId") instanceof Number n ? n.longValue() : null;
        BigDecimal qty = body.get("offeredQuantity") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        if (qty.compareTo(BigDecimal.ZERO) <= 0) throw new BadRequestException("Offered quantity must be > 0");
        BigDecimal unitPrice = body.get("unitPrice") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        String msg = stringVal(body.get("message"), "");
        String currency = InputValidator.normalizeCurrency(stringVal(body.get("currency"), "ETB"));

        Map<String, Object> offer = ecoRepo.createWantedOffer(wantedId, ownerId, materialId, qty, unitPrice, currency, msg);
        long requesterId = ((Number) wanted.get("requester_id")).longValue();
        notificationService.notify(requesterId, "WANTED_OFFER", "New supply offer received",
                "A material owner offered " + qty + " units for your wanted request: " + wanted.get("title"), "WANTED", wantedId);
        return offer;
    }

    public Map<String, Object> respondOffer(long offerId, long actorId, UserRole role, boolean accept) {
        var offer = ecoRepo.findOfferById(offerId).orElseThrow(() -> new NotFoundException("Offer not found"));
        long wantedRequesterId = ((Number) offer.get("wanted_requester_id")).longValue();
        if (wantedRequesterId != actorId && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only the wanted request creator can accept or decline offers");
        }
        String next = accept ? "ACCEPTED" : "DECLINED";
        ecoRepo.updateOfferStatus(offerId, next);
        if (accept) {
            long wantedId = ((Number) offer.get("wanted_request_id")).longValue();
            ecoRepo.updateWantedStatus(wantedId, "MATCHED");
        }
        long ownerId = ((Number) offer.get("owner_id")).longValue();
        notificationService.notify(ownerId, "WANTED_OFFER_" + next, "Supply offer " + next.toLowerCase(),
                "Your supply offer for '" + offer.get("wanted_title") + "' was " + next.toLowerCase() + ".", "WANTED", offerId);
        return ecoRepo.findOfferById(offerId).orElseThrow();
    }

    // --- 3. Watchlist & Saved Searches ---
    public List<Map<String, Object>> listWatchlist(long userId) {
        return ecoRepo.listSavedMaterials(userId);
    }

    public void addToWatchlist(long userId, long materialId) {
        materialRepo.findById(materialId).orElseThrow(() -> new NotFoundException("Material not found"));
        ecoRepo.saveMaterial(userId, materialId);
    }

    public void removeFromWatchlist(long userId, long materialId) {
        ecoRepo.unsaveMaterial(userId, materialId);
    }

    public List<Map<String, Object>> listSavedSearches(long userId) {
        return ecoRepo.listSavedSearches(userId);
    }

    public Map<String, Object> createSavedSearch(long userId, Map<String, Object> body) {
        String name = stringVal(body.get("name"), "");
        if (name.isBlank()) throw new BadRequestException("Alert name is required");
        String keyword = stringVal(body.get("keyword"), null);
        Long catId = body.get("categoryId") instanceof Number n ? n.longValue() : null;
        String city = stringVal(body.get("city"), null);
        BigDecimal minQty = body.get("minQuantity") instanceof Number n ? new BigDecimal(n.toString()) : null;
        BigDecimal maxPrice = body.get("maxPrice") instanceof Number n ? new BigDecimal(n.toString()) : null;
        return ecoRepo.createSavedSearch(userId, name, keyword, catId, city, minQty, maxPrice);
    }

    public void deleteSavedSearch(long id, long userId) {
        ecoRepo.deleteSavedSearch(id, userId);
    }

    // --- 4. Price Benchmarks ---
    public List<Map<String, Object>> listBenchmarks() {
        return ecoRepo.listPriceBenchmarks();
    }

    public Map<String, Object> upsertBenchmark(User admin, Map<String, Object> body, String ip) {
        Long catId = body.get("categoryId") instanceof Number n ? n.longValue() : null;
        if (catId == null) throw new BadRequestException("categoryId is required");
        String city = stringVal(body.get("city"), "Addis Ababa");
        String grade = stringVal(body.get("grade"), "HIGH").toUpperCase();
        BigDecimal minP = body.get("minPrice") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        BigDecimal avgP = body.get("avgPrice") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        BigDecimal maxP = body.get("maxPrice") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        String currency = InputValidator.normalizeCurrency(stringVal(body.get("currency"), "ETB"));
        String trend = stringVal(body.get("trend"), "STABLE").toUpperCase();

        var updated = ecoRepo.upsertPriceBenchmark(catId, city, grade, minP, avgP, maxP, currency, trend);
        auditLogRepo.log(admin.getId(), admin.getEmail(), "BENCHMARK_UPDATED", "PRICE_BENCHMARK", catId,
                "Updated spot price benchmark for " + city + " (" + grade + ")", ip);
        return updated;
    }

    // --- 5. Company Branches & Fleet ---
    public List<Map<String, Object>> listMyBranches(long userId, UserRole role) {
        Company c = requireCompany(userId, role);
        return ecoRepo.listBranches(c.getId());
    }

    public Map<String, Object> createBranch(long userId, UserRole role, Map<String, Object> body) {
        Company c = requireCompany(userId, role);
        String name = stringVal(body.get("branchName"), "");
        String city = stringVal(body.get("city"), "");
        String addr = stringVal(body.get("address"), "");
        if (name.isBlank() || city.isBlank() || addr.isBlank()) {
            throw new BadRequestException("Branch name, city, and address are required");
        }
        String phone = stringVal(body.get("phone"), c.getPhoneNumber());
        BigDecimal cap = body.get("intakeCapacityTons") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.valueOf(50);
        String hours = stringVal(body.get("operatingHours"), "Mon-Sat 08:00-17:00");
        return ecoRepo.createBranch(c.getId(), name, city, addr, phone, cap, hours);
    }

    public List<Map<String, Object>> listMyFleet(long userId, UserRole role) {
        Company c = requireCompany(userId, role);
        return ecoRepo.listFleetVehicles(c.getId());
    }

    public Map<String, Object> createFleetVehicle(long userId, UserRole role, Map<String, Object> body) {
        Company c = requireCompany(userId, role);
        String name = stringVal(body.get("vehicleName"), "");
        String plate = stringVal(body.get("plateNumber"), "");
        if (name.isBlank() || plate.isBlank()) throw new BadRequestException("Vehicle name and plate number are required");
        String type = stringVal(body.get("vehicleType"), "FLATBED_TRUCK").toUpperCase();
        BigDecimal cap = body.get("capacityKg") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.valueOf(3000);
        String driver = stringVal(body.get("driverName"), "");
        String phone = stringVal(body.get("driverPhone"), "");
        return ecoRepo.createFleetVehicle(c.getId(), name, plate, type, cap, driver, phone);
    }

    public void updateFleetStatus(long vehicleId, long userId, UserRole role, String status) {
        Company c = requireCompany(userId, role);
        var v = ecoRepo.findVehicleById(vehicleId).orElseThrow(() -> new NotFoundException("Vehicle not found"));
        if (((Number) v.get("company_id")).longValue() != c.getId()) {
            throw new ForbiddenException("Vehicle does not belong to your company");
        }
        ecoRepo.updateVehicleStatus(vehicleId, status.toUpperCase());
    }

    // --- 6. Recurring Pickup Schedules ---
    public List<Map<String, Object>> listSchedules(long userId, UserRole role) {
        Long companyId = role == UserRole.RECYCLING_COMPANY
                ? companyRepo.findByUserId(userId).map(Company::getId).orElse(null)
                : null;
        return ecoRepo.listSchedulesForUser(userId, companyId);
    }

    public Map<String, Object> createSchedule(long userId, UserRole role, Map<String, Object> body) {
        Long catId = body.get("categoryId") instanceof Number n ? n.longValue() : null;
        if (catId == null) throw new BadRequestException("categoryId is required");
        String title = stringVal(body.get("title"), "");
        String city = stringVal(body.get("city"), "");
        String address = stringVal(body.get("address"), "");
        if (title.isBlank() || city.isBlank() || address.isBlank()) {
            throw new BadRequestException("Title, city, and address are required");
        }
        BigDecimal qty = body.get("estimatedQuantity") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.valueOf(50);
        String freq = stringVal(body.get("frequency"), "WEEKLY").toUpperCase();
        String day = stringVal(body.get("preferredDay"), "MONDAY").toUpperCase();
        String win = stringVal(body.get("timeWindow"), "09:00 - 12:00");
        String unit = stringVal(body.get("unit"), "kg");
        int routeOrder = body.get("routeOrder") instanceof Number n ? n.intValue() : 1;

        Long collectorId = role == UserRole.INDIVIDUAL_COLLECTOR ? userId : null;
        Long companyId = role == UserRole.RECYCLING_COMPANY
                ? companyRepo.findByUserId(userId).map(Company::getId).orElse(null)
                : null;
        return ecoRepo.createSchedule(userId, collectorId, companyId, catId, title, freq, day, win, city, address, qty, unit, routeOrder);
    }

    public Map<String, Object> updateScheduleStatus(long id, long userId, UserRole role, String status) {
        var sched = ecoRepo.findScheduleById(id).orElseThrow(() -> new NotFoundException("Schedule not found"));
        long ownerId = ((Number) sched.get("owner_id")).longValue();
        Long colId = sched.get("collector_id") instanceof Number n ? n.longValue() : null;
        if (ownerId != userId && (colId == null || colId != userId) && role != UserRole.ADMIN) {
            throw new ForbiddenException("Access denied for this schedule");
        }
        ecoRepo.updateScheduleStatus(id, status.toUpperCase());
        return ecoRepo.findScheduleById(id).orElseThrow();
    }

    // --- 7. Digital E-Manifests & Weighbridge ---
    public void ensureManifestOnAccept(Connection conn, long requestId) throws SQLException {
        String code = "MF-" + requestId + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        String handoff = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        ecoRepo.createManifestInTx(conn, requestId, code, handoff);
    }

    public void issueImpactAndRewardsOnComplete(Connection conn, MaterialRequest req, Material mat, long txId) throws SQLException {
        if (txId <= 0) return;
        ImpactMetrics est = estimateEnvironmentalImpact(mat.getCategoryName(), req.getRequestedQuantity());
        String certPrefix = "IMP-" + txId + "-";
        ecoRepo.issueImpactCertificateInTx(conn, req.getRequesterId(), txId,
                certPrefix + "C", mat.getCategoryName(), req.getRequestedQuantity(),
                est.co2Kg(), est.waterL(), est.energyKwh(), est.carbonCredits());
        ecoRepo.issueImpactCertificateInTx(conn, req.getOwnerId(), txId,
                certPrefix + "O", mat.getCategoryName(), req.getRequestedQuantity(),
                est.co2Kg(), est.waterL(), est.energyKwh(), est.carbonCredits());

        int points = Math.max(15, req.getRequestedQuantity().intValue() / 5);
        ecoRepo.awardEcoPointsInTx(conn, req.getRequesterId(), points, "COLLECTION_COMPLETED",
                "Completed recovery of " + req.getRequestedQuantity() + " " + mat.getUnit() + " (" + mat.getTitle() + ")", req.getId());
        ecoRepo.awardEcoPointsInTx(conn, req.getOwnerId(), points, "MATERIAL_SUPPLIED",
                "Supplied " + req.getRequestedQuantity() + " " + mat.getUnit() + " for recycling (" + mat.getTitle() + ")", req.getId());
    }

    public List<Map<String, Object>> listMyManifests(long userId) {
        return ecoRepo.listManifestsForUser(userId);
    }

    public Map<String, Object> signOwnerManifest(long requestId, long userId, UserRole role, String notes) {
        var m = ecoRepo.findManifestByRequestId(requestId).orElseThrow(() -> new NotFoundException("Manifest not found"));
        if (((Number) m.get("owner_id")).longValue() != userId && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only the material owner can sign handoff");
        }
        ecoRepo.updateManifestOwnerSignoff(requestId, notes);
        long reqUserId = ((Number) m.get("requester_id")).longValue();
        notificationService.notify(reqUserId, "MANIFEST_SIGNED",
                "Owner signed E-Manifest #" + m.get("manifest_number"),
                "The material owner signed the digital handoff manifest. Proceed with pickup verification.",
                "REQUEST", requestId);
        return ecoRepo.findManifestByRequestId(requestId).orElseThrow();
    }

    public Map<String, Object> recordCollectorHandoff(long requestId, long userId, UserRole role, Map<String, Object> body) {
        var m = ecoRepo.findManifestByRequestId(requestId).orElseThrow(() -> new NotFoundException("Manifest not found"));
        if (((Number) m.get("requester_id")).longValue() != userId && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only the assigned collector/company can record pickup handoff");
        }
        Long vehicleId = body.get("vehicleId") instanceof Number n ? n.longValue() : null;
        String driver = stringVal(body.get("driverName"), null);
        String coords = stringVal(body.get("pickupCoordinates"), "");
        boolean safety = !(body.get("safetyChecklistPassed") instanceof Boolean b) || b;
        String notes = stringVal(body.get("inspectionNotes"), null);
        ecoRepo.updateManifestCollectorHandoff(requestId, vehicleId, driver, coords, safety, notes);
        long ownerId = ((Number) m.get("owner_id")).longValue();
        notificationService.notify(ownerId, "MANIFEST_IN_TRANSIT",
                "Pickup started: E-Manifest #" + m.get("manifest_number"),
                "Collector completed pickup safety checklist" + (driver != null ? " (Driver: " + driver + ")" : "") + ".",
                "REQUEST", requestId);
        return ecoRepo.findManifestByRequestId(requestId).orElseThrow();
    }

    public Map<String, Object> recordWeighbridge(long requestId, long userId, UserRole role, Map<String, Object> body) {
        var m = ecoRepo.findManifestByRequestId(requestId).orElseThrow(() -> new NotFoundException("Manifest not found"));
        long reqUserId = ((Number) m.get("requester_id")).longValue();
        if (role != UserRole.RECYCLING_COMPANY && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only verified recycling companies or admins can submit weighbridge tickets");
        }
        if (role == UserRole.RECYCLING_COMPANY && reqUserId != userId) {
            throw new ForbiddenException("You can only weigh manifests for your own requests");
        }
        BigDecimal gross = body.get("grossWeightKg") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        BigDecimal tare = body.get("tareWeightKg") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        if (gross.compareTo(tare) < 0) {
            throw new BadRequestException("Gross weight cannot be less than tare weight");
        }
        BigDecimal net = gross.subtract(tare);
        BigDecimal contam = body.get("contaminationPercent") instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
        String grade = stringVal(body.get("inspectionGrade"), "GRADE_A").toUpperCase();
        String notes = stringVal(body.get("inspectionNotes"), null);
        String status = "REJECTED".equals(grade) ? "DISPUTED" : "WEIGHED";
        ecoRepo.updateManifestWeighbridge(requestId, gross, tare, net, contam, grade, notes, status);
        long ownerId = ((Number) m.get("owner_id")).longValue();
        notificationService.notify(ownerId, "MANIFEST_WEIGHED",
                "Weighbridge ticket recorded: " + net + " kg net (" + grade + ")",
                "Facility weighed shipment #" + m.get("manifest_number") + " at " + net + " kg net weight with grade " + grade + ".",
                "REQUEST", requestId);
        return ecoRepo.findManifestByRequestId(requestId).orElseThrow();
    }

    // --- 8. Counter-Offers ---
    public List<Map<String, Object>> listCounterOffers(long requestId, long userId, UserRole role) {
        MaterialRequest req = requestRepo.findById(requestId).orElseThrow(() -> new NotFoundException("Request not found"));
        if (!req.getOwnerId().equals(userId) && !req.getRequesterId().equals(userId) && role != UserRole.ADMIN) {
            throw new ForbiddenException("Access denied");
        }
        return ecoRepo.listCounterOffers(requestId);
    }

    public Map<String, Object> createCounterOffer(long requestId, long userId, UserRole role, Map<String, Object> body) {
        MaterialRequest req = requestRepo.findById(requestId).orElseThrow(() -> new NotFoundException("Request not found"));
        if (!req.getOwnerId().equals(userId) && !req.getRequesterId().equals(userId) && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only request participants can submit counter-offers");
        }
        BigDecimal price = body.get("proposedPrice") instanceof Number n ? new BigDecimal(n.toString()) : req.getProposedPrice();
        BigDecimal qty = body.get("proposedQuantity") instanceof Number n ? new BigDecimal(n.toString()) : req.getRequestedQuantity();
        if (qty.compareTo(BigDecimal.ZERO) <= 0) throw new BadRequestException("Quantity must be > 0");
        String note = stringVal(body.get("note"), "");

        Map<String, Object> offer = ecoRepo.createCounterOffer(requestId, userId, price, qty, note);
        long recipient = req.getOwnerId().equals(userId) ? req.getRequesterId() : req.getOwnerId();
        notificationService.notify(recipient, "COUNTER_OFFER", "New counter-offer on Request #" + requestId,
                "Proposed " + qty + " " + req.getMaterialUnit() + " at " + price + " " + req.getCurrency(), "REQUEST", requestId);
        return offer;
    }

    public Map<String, Object> respondCounterOffer(long offerId, long userId, UserRole role, boolean accept) {
        var offer = ecoRepo.findCounterOfferById(offerId).orElseThrow(() -> new NotFoundException("Counter-offer not found"));
        long reqId = ((Number) offer.get("request_id")).longValue();
        MaterialRequest req = requestRepo.findById(reqId).orElseThrow(() -> new NotFoundException("Request not found"));
        if (!req.getOwnerId().equals(userId) && !req.getRequesterId().equals(userId) && role != UserRole.ADMIN) {
            throw new ForbiddenException("Only request participants can respond");
        }
        if (((Number) offer.get("proposer_id")).longValue() == userId) {
            throw new BadRequestException("You cannot accept or reject your own counter-offer");
        }
        ecoRepo.respondCounterOffer(offerId, accept ? "ACCEPTED" : "REJECTED");
        return ecoRepo.findCounterOfferById(offerId).orElseThrow();
    }

    // --- 9. Smart Matching ---
    public List<Map<String, Object>> getSmartMatches(long userId, UserRole role) {
        List<Map<String, Object>> matches = new ArrayList<>();
        if (role == UserRole.MATERIAL_OWNER) {
            var myListings = materialRepo.findByOwner(userId, 1, 20);
            var openWanted = ecoRepo.listWantedRequests(null, null, "OPEN");
            for (Material m : myListings) {
                for (var w : openWanted) {
                    int score = 0;
                    if (m.getCategoryId().equals(((Number) w.get("category_id")).longValue())) score += 45;
                    if (m.getCity().equalsIgnoreCase(String.valueOf(w.get("city")))) score += 30;
                    BigDecimal reqQty = new BigDecimal(w.get("required_quantity").toString());
                    if (m.getAvailableQuantity().compareTo(reqQty) >= 0) score += 25;
                    if (score >= 45) {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("matchScore", score);
                        item.put("matchType", "WANTED_TENDER");
                        item.put("materialId", m.getId());
                        item.put("materialTitle", m.getTitle());
                        item.put("wantedId", w.get("id"));
                        item.put("wantedTitle", w.get("title"));
                        item.put("city", w.get("city"));
                        item.put("requiredQuantity", w.get("required_quantity"));
                        item.put("unit", w.get("unit"));
                        item.put("requesterName", w.get("company_name") != null ? w.get("company_name") : w.get("requester_name"));
                        matches.add(item);
                    }
                }
            }
        } else {
            var candidates = ecoRepo.findCandidateMaterialsForMatching(null, null);
            for (var c : candidates) {
                int score = 60;
                if ("HIGH".equals(c.get("quality")) || "INDUSTRIAL_GRADE".equals(c.get("quality"))) score += 20;
                if ("FREE".equals(c.get("pricing_type"))) score += 15;
                Map<String, Object> item = new LinkedHashMap<>(c);
                item.put("matchScore", Math.min(99, score));
                item.put("matchType", "AVAILABLE_FEEDSTOCK");
                matches.add(item);
            }
        }
        matches.sort(Comparator.comparingInt((Map<String, Object> m) -> ((Number) m.get("matchScore")).intValue()).reversed());
        return matches.size() > 15 ? matches.subList(0, 15) : matches;
    }

    // --- 10. Impact, Reviews, Webhooks, Support Tickets ---
    public Map<String, Object> getMyImpact(long userId) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("summary", ecoRepo.getImpactSummary(userId));
        res.put("certificates", ecoRepo.listImpactCertificatesByUser(userId));
        res.put("ledger", ecoRepo.listEcoLedger(userId));
        return res;
    }

    public List<Map<String, Object>> getLeaderboard() {
        return ecoRepo.getSustainabilityLeaderboard();
    }

    public Map<String, Object> getUserReviews(long userId) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("summary", ecoRepo.getUserRatingSummary(userId));
        res.put("reviews", ecoRepo.listReviewsForUser(userId));
        return res;
    }

    public Map<String, Object> submitReview(long reviewerId, Map<String, Object> body) {
        Long txId = body.get("transactionId") instanceof Number n ? n.longValue() : null;
        if (txId == null) throw new BadRequestException("transactionId is required");
        var tx = ecoRepo.getTransactionById(txId);
        if (tx == null) throw new NotFoundException("Transaction not found");

        long ownerId = ((Number) tx.get("owner_id")).longValue();
        long collectorId = ((Number) tx.get("collector_id")).longValue();
        if (reviewerId != ownerId && reviewerId != collectorId) {
            throw new ForbiddenException("Only transaction participants can leave a review");
        }
        long revieweeId = reviewerId == ownerId ? collectorId : ownerId;
        int rating = body.get("rating") instanceof Number n ? n.intValue() : 0;
        if (rating < 1 || rating > 5) throw new BadRequestException("Rating must be between 1 and 5");
        String comment = stringVal(body.get("comment"), "");
        return ecoRepo.createReview(txId, reviewerId, revieweeId, rating, comment);
    }

    public List<Map<String, Object>> listMyWebhooks(long userId) {
        return ecoRepo.listWebhooksByUser(userId);
    }

    public Map<String, Object> createWebhook(long userId, UserRole role, Map<String, Object> body) {
        if (role != UserRole.RECYCLING_COMPANY && role != UserRole.ADMIN) {
            throw new ForbiddenException("Webhooks are available for recycling companies and administrators");
        }
        String url = stringVal(body.get("targetUrl"), "");
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            throw new BadRequestException("Valid HTTP/HTTPS targetUrl is required");
        }
        String event = stringVal(body.get("eventType"), "COLLECTION_COMPLETED").toUpperCase();
        String hint = stringVal(body.get("secretHint"), "whsec_****");
        Long compId = companyRepo.findByUserId(userId).map(Company::getId).orElse(null);
        return ecoRepo.createWebhook(userId, compId, url, event, hint);
    }

    public void toggleWebhook(long id, long userId) {
        ecoRepo.toggleWebhook(id, userId);
    }

    public List<Map<String, Object>> listMyTickets(long userId) {
        return ecoRepo.listTicketsByUser(userId);
    }

    public Map<String, Object> createTicket(long userId, Map<String, Object> body) {
        String subject = stringVal(body.get("subject"), "");
        String desc = stringVal(body.get("description"), "");
        if (subject.isBlank() || desc.isBlank()) throw new BadRequestException("Subject and description are required");
        String cat = stringVal(body.get("category"), "GENERAL").toUpperCase();
        String priority = stringVal(body.get("priority"), "MEDIUM").toUpperCase();
        Map<String, Object> created = ecoRepo.createTicket(userId, subject, cat, priority, desc);
        notificationService.notify(userId, "SUPPORT_TICKET_OPENED",
                "Support Ticket Opened: " + subject,
                "Your support ticket #" + created.get("id") + " (" + priority + ") has been logged. Our team will respond soon.",
                "SUPPORT", ((Number) created.get("id")).longValue());
        if (emailService != null && appConfig != null) {
            String inbox = appConfig.getSupportInboxEmail();
            if (inbox != null && !inbox.isBlank()) {
                emailService.sendAsync(inbox, "[Support Ticket #" + created.get("id") + "] " + subject,
                        "SUPPORT_TICKET_ADMIN",
                        "<p>New support ticket submitted by user #" + userId + " (Priority: " + priority + "):</p><p>" + desc + "</p>");
            }
        }
        return created;
    }

    // --- Admin Ecosystem Operations ---
    public List<Map<String, Object>> adminListManifests() { return ecoRepo.listAllManifests(); }
    public Map<String, Object> adminVerifyManifest(long reqId, User admin, String status, String notes, String ip) {
        ecoRepo.updateManifestStatus(reqId, status.toUpperCase(), notes);
        auditLogRepo.log(admin.getId(), admin.getEmail(), "MANIFEST_" + status.toUpperCase(), "MANIFEST", reqId,
                "Admin updated manifest for request #" + reqId + " to " + status, ip);
        var updated = ecoRepo.findManifestByRequestId(reqId).orElseThrow();
        long ownerId = ((Number) updated.get("owner_id")).longValue();
        long requesterId = ((Number) updated.get("requester_id")).longValue();
        notificationService.notify(ownerId, "MANIFEST_AUDIT", "Manifest #" + updated.get("manifest_number") + " " + status,
                "An administrator updated your collection manifest status to " + status + ".", "REQUEST", reqId);
        notificationService.notify(requesterId, "MANIFEST_AUDIT", "Manifest #" + updated.get("manifest_number") + " " + status,
                "An administrator updated your collection manifest status to " + status + ".", "REQUEST", reqId);
        return updated;
    }
    public List<Map<String, Object>> adminListReviews() { return ecoRepo.listAllReviews(); }
    public void adminDeleteReview(long id, User admin, String ip) {
        ecoRepo.deleteReview(id);
        auditLogRepo.log(admin.getId(), admin.getEmail(), "REVIEW_DELETED", "REVIEW", id, "Removed review #" + id, ip);
    }
    public List<Map<String, Object>> adminListTickets() { return ecoRepo.listAllTickets(); }
    public Map<String, Object> adminReplyTicket(long id, User admin, String status, String reply, String ip) {
        var updated = ecoRepo.replyTicket(id, status.toUpperCase(), reply, admin.getId());
        auditLogRepo.log(admin.getId(), admin.getEmail(), "TICKET_UPDATED", "SUPPORT_TICKET", id,
                "Updated support ticket #" + id + " to " + status, ip);
        long ticketOwnerId = ((Number) updated.get("user_id")).longValue();
        notificationService.notify(ticketOwnerId, "SUPPORT_TICKET_REPLY",
                "Reply to Support Ticket #" + id,
                "Admin response (" + status.toUpperCase() + "): " + (reply != null ? reply : "Status updated"),
                "SUPPORT", id);
        return updated;
    }
    public List<Map<String, Object>> adminListCertificates() { return ecoRepo.listAllImpactCertificates(); }
    public List<Map<String, Object>> adminListWebhooks() { return ecoRepo.listAllWebhooks(); }
    public List<Map<String, Object>> adminListSchedules() { return ecoRepo.listAllSchedules(); }
    public void adminSetFeatured(long materialId, User admin, boolean featured, String ip) {
        ecoRepo.setMaterialFeatured(materialId, featured);
        auditLogRepo.log(admin.getId(), admin.getEmail(), "MATERIAL_FEATURED", "MATERIAL", materialId,
                "Set featured=" + featured + " on material #" + materialId, ip);
    }

    private Company requireCompany(long userId, UserRole role) {
        if (role != UserRole.RECYCLING_COMPANY) {
            throw new ForbiddenException("Only recycling companies can manage company branches and fleet");
        }
        return companyRepo.findByUserId(userId).orElseThrow(() -> new NotFoundException("Company profile not found"));
    }

    private String stringVal(Object obj, String fallback) {
        return obj != null && !obj.toString().isBlank() ? obj.toString().trim() : fallback;
    }
}
