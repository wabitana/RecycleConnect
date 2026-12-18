package com.recycleconnect;

import com.recycleconnect.config.ServiceRegistry;
import com.recycleconnect.dto.LoginRequest;
import com.recycleconnect.dto.MaterialCreateRequest;
import com.recycleconnect.dto.MaterialFilter;
import com.recycleconnect.dto.RegisterRequest;
import com.recycleconnect.dto.RequestActionDto;
import com.recycleconnect.dto.RequestCreateDto;
import com.recycleconnect.dto.UserDto;
import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.MaterialAvailability;
import com.recycleconnect.enums.ReportStatus;
import com.recycleconnect.enums.RequestStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.exceptions.ConflictException;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.UnauthorizedException;
import com.recycleconnect.exceptions.ValidationException;
import com.recycleconnect.models.Material;
import com.recycleconnect.models.MaterialRequest;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RecycleConnectIntegrationTest {
    private ServiceRegistry registry;

    @BeforeEach
    void setUp() throws Exception {
        registry = TestDatabaseHelper.createTestRegistry();
    }

    @AfterEach
    void tearDown() {
        if (registry != null) {
            registry.close();
        }
    }

    @Test
    void authRegistrationLoginAndSecurityChecks() {
        // Admin self-registration must be blocked
        RegisterRequest adminAttempt = new RegisterRequest();
        adminAttempt.setFullName("Hacker");
        adminAttempt.setEmail("hacker@example.et");
        adminAttempt.setPassword("SecurePass1");
        adminAttempt.setRole("ADMIN");
        adminAttempt.setCity("Addis Ababa");
        assertThrows(ValidationException.class, () -> registry.getAuthService().register(adminAttempt, "127.0.0.1"));

        // Register Material Owner
        UserDto owner = registerUser("Abebe Owner", "abebe@example.et", "MATERIAL_OWNER", "Addis Ababa");
        assertEquals(UserRole.MATERIAL_OWNER, owner.getRole());

        // Duplicate email must fail with 409
        assertThrows(ConflictException.class, () ->
                registerUser("Abebe Clone", "abebe@example.et", "MATERIAL_OWNER", "Addis Ababa"));

        // Stored password must be BCrypt hashed
        User stored = registry.getUserRepository().findByEmail("abebe@example.et").orElseThrow();
        assertNotEquals("RecyclePass1", stored.getPasswordHash());
        assertTrue(PasswordUtil.verify("RecyclePass1", stored.getPasswordHash()));

        // Invalid login fails
        LoginRequest badLogin = new LoginRequest();
        badLogin.setEmail("abebe@example.et");
        badLogin.setPassword("WrongPass1");
        assertThrows(UnauthorizedException.class, () -> registry.getAuthService().login(badLogin, "127.0.0.1"));

        // Password reset flow
        String resetToken = registry.getAuthService().initiatePasswordReset("abebe@example.et");
        assertNotNull(resetToken);
        registry.getAuthService().resetPassword(resetToken, "NewRecycle2026");

        LoginRequest goodLogin = new LoginRequest();
        goodLogin.setEmail("abebe@example.et");
        goodLogin.setPassword("NewRecycle2026");
        UserDto loggedIn = registry.getAuthService().login(goodLogin, "127.0.0.1");
        assertEquals(owner.getId(), loggedIn.getId());
    }

    @Test
    void fullMaterialRequestAndCollectionWorkflow() {
        User admin = createAdmin();
        UserDto owner = registerUser("Selam Owner", "selam@example.et", "MATERIAL_OWNER", "Addis Ababa");
        UserDto collector = registerUser("Dawit Collector", "dawit@example.et", "INDIVIDUAL_COLLECTOR", "Addis Ababa");
        UserDto otherOwner = registerUser("Other Owner", "other@example.et", "MATERIAL_OWNER", "Adama");

        long plasticCategoryId = registry.getCategoryRepository().findAll(true).get(0).getId();

        // Collector cannot create material
        assertThrows(ForbiddenException.class, () ->
                registry.getMaterialService().createMaterial(collector.getId(), UserRole.INDIVIDUAL_COLLECTOR,
                        sampleMaterial(plasticCategoryId, "Illegal", "500")));

        // Owner publishes 500 kg material
        Material material = registry.getMaterialService().createMaterial(
                owner.getId(), UserRole.MATERIAL_OWNER, sampleMaterial(plasticCategoryId, "Clean PET Bottles", "500"));
        assertEquals(0, new BigDecimal("500").compareTo(material.getAvailableQuantity()));

        // Other owner cannot edit or delete
        assertThrows(ForbiddenException.class, () ->
                registry.getMaterialService().deleteMaterial(material.getId(), otherOwner.getId(), UserRole.MATERIAL_OWNER));

        // Upload image
        byte[] fakePng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        var img = registry.getMaterialService().addImage(
                material.getId(), owner.getId(), UserRole.MATERIAL_OWNER,
                "bottles.png", "image/png", fakePng.length, new ByteArrayInputStream(fakePng), true);
        assertNotNull(img.getUrl());

        // Search filter
        MaterialFilter filter = new MaterialFilter();
        filter.setSearch("PET Bottles");
        filter.setCity("Addis");
        var searchRes = registry.getMaterialService().searchPublicMaterials(filter);
        assertEquals(1, searchRes.getTotalItems());

        // Collector submits request for 200 kg
        RequestCreateDto reqDto = new RequestCreateDto();
        reqDto.setMaterialId(material.getId());
        reqDto.setRequestedQuantity(new BigDecimal("200"));
        reqDto.setProposedPrice(new BigDecimal("8000"));
        reqDto.setCurrency("ETB");
        reqDto.setRequestType("PURCHASE");
        reqDto.setMessage("Can pick up tomorrow morning.");
        MaterialRequest createdReq = registry.getMaterialRequestService()
                .createRequest(collector.getId(), UserRole.INDIVIDUAL_COLLECTOR, reqDto);
        assertEquals(RequestStatus.PENDING, createdReq.getStatus());

        // Owner received notification
        var ownerNotifs = registry.getNotificationService().getUserNotifications(owner.getId(), 10);
        assertEquals(1L, ownerNotifs.get("unreadCount"));

        // Invalid transition PENDING -> COMPLETED must fail
        assertThrows(ConflictException.class, () ->
                registry.getMaterialRequestService().completeCollection(createdReq.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null));

        // Owner accepts request -> 300 kg remains available, 200 kg reserved
        MaterialRequest accepted = registry.getMaterialRequestService()
                .acceptRequest(createdReq.getId(), owner.getId(), UserRole.MATERIAL_OWNER, new RequestActionDto());
        assertEquals(RequestStatus.ACCEPTED, accepted.getStatus());

        Material afterAccept = registry.getMaterialRepository().findById(material.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("300").compareTo(afterAccept.getAvailableQuantity()));
        assertEquals(0, new BigDecimal("200").compareTo(afterAccept.getReservedQuantity()));
        assertEquals(MaterialAvailability.PARTIALLY_RESERVED, afterAccept.getAvailabilityStatus());

        // Messaging authorization: participants can message, unrelated user is blocked
        assertNotNull(accepted.getConversationId());
        registry.getMessageService().sendMessage(accepted.getConversationId(), collector.getId(), UserRole.INDIVIDUAL_COLLECTOR, "On my way");
        assertThrows(ForbiddenException.class, () ->
                registry.getMessageService().getMessages(accepted.getConversationId(), otherOwner.getId(), UserRole.MATERIAL_OWNER));
        assertEquals(1, registry.getMessageService().getMessages(accepted.getConversationId(), owner.getId(), UserRole.MATERIAL_OWNER).size());

        // Mark ready -> Complete
        MaterialRequest ready = registry.getMaterialRequestService()
                .markReadyForCollection(accepted.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null);
        assertEquals(RequestStatus.READY_FOR_COLLECTION, ready.getStatus());

        MaterialRequest completed = registry.getMaterialRequestService()
                .completeCollection(ready.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null);
        assertEquals(RequestStatus.COMPLETED, completed.getStatus());

        // Transaction & admin dashboard updated
        var txs = registry.getMaterialRequestService().getUserTransactions(collector.getId());
        assertEquals(1, txs.size());
        var dashboard = registry.getAdminService().getDashboardStats();
        assertEquals(1L, dashboard.getCompletedCollections());
        assertEquals(200.0, dashboard.getTotalRecycledQuantity(), 0.01);

        // Report submission & resolution
        var report = registry.getReportService().submitReport(collector.getId(), "MATERIAL", material.getId(), "Check weight", "Verification check");
        var resolved = registry.getAdminService().resolveReport(report.getId(), ReportStatus.RESOLVED, "Checked", admin, "127.0.0.1");
        assertEquals(ReportStatus.RESOLVED, resolved.getStatus());
    }

    @Test
    void concurrentAcceptRequestsNeverOverAllocateQuantity() throws Exception {
        User admin = createAdmin();
        UserDto owner = registerUser("Bulk Owner", "bulk@example.et", "MATERIAL_OWNER", "Addis Ababa");
        UserDto compA = registerCompany("Company A", "compa@example.et", "TIN-A-100");
        UserDto compB = registerCompany("Company B", "compb@example.et", "TIN-B-200");

        // Unverified company cannot request
        long catId = registry.getCategoryRepository().findAll(true).get(0).getId();
        Material material = registry.getMaterialService().createMaterial(
                owner.getId(), UserRole.MATERIAL_OWNER, sampleMaterial(catId, "HDPE Scrap", "500"));

        RequestCreateDto blockedReq = new RequestCreateDto();
        blockedReq.setMaterialId(material.getId());
        blockedReq.setRequestedQuantity(new BigDecimal("300"));
        blockedReq.setProposedPrice(new BigDecimal("9000"));
        blockedReq.setRequestType("COLLECTION");
        assertThrows(ForbiddenException.class, () ->
                registry.getMaterialRequestService().createRequest(compA.getId(), UserRole.RECYCLING_COMPANY, blockedReq));

        // Company A uploads document -> other user cannot access -> admin approves both companies
        byte[] pdfBytes = "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8);
        var doc = registry.getCompanyService().uploadDocument(
                compA.getId(), UserRole.RECYCLING_COMPANY, "BUSINESS_LICENSE", "license.pdf",
                "application/pdf", pdfBytes.length, new ByteArrayInputStream(pdfBytes));
        assertThrows(ForbiddenException.class, () ->
                registry.getCompanyService().authorizeDocumentAccess(compB.getId(), UserRole.RECYCLING_COMPANY, doc.getStoredFilename()));

        registry.getAdminService().updateCompanyVerification(compA.getCompanyId(), VerificationStatus.VERIFIED, null, admin, "127.0.0.1");
        registry.getAdminService().updateCompanyVerification(compB.getCompanyId(), VerificationStatus.VERIFIED, null, admin, "127.0.0.1");

        // Both verified companies request 300 kg out of 500 kg available
        MaterialRequest reqA = registry.getMaterialRequestService().createRequest(compA.getId(), UserRole.RECYCLING_COMPANY, blockedReq);
        MaterialRequest reqB = registry.getMaterialRequestService().createRequest(compB.getId(), UserRole.RECYCLING_COMPANY, blockedReq);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger conflicts = new AtomicInteger(0);

        Future<?> f1 = pool.submit(() -> {
            startGate.await();
            try {
                registry.getMaterialRequestService().acceptRequest(reqA.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null);
                successes.incrementAndGet();
            } catch (ConflictException ex) {
                conflicts.incrementAndGet();
            }
            return null;
        });

        Future<?> f2 = pool.submit(() -> {
            startGate.await();
            try {
                registry.getMaterialRequestService().acceptRequest(reqB.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null);
                successes.incrementAndGet();
            } catch (ConflictException ex) {
                conflicts.incrementAndGet();
            }
            return null;
        });

        startGate.countDown();
        f1.get();
        f2.get();
        pool.shutdown();

        assertEquals(1, successes.get(), "Exactly one 300kg request should succeed out of 500kg");
        assertEquals(1, conflicts.get(), "Second 300kg request must fail with ConflictException");

        Material finalMat = registry.getMaterialRepository().findById(material.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("200").compareTo(finalMat.getAvailableQuantity()));
        assertEquals(0, new BigDecimal("300").compareTo(finalMat.getReservedQuantity()));

        // Cancelling the accepted request must restore the 300 kg
        long acceptedId = registry.getMaterialRequestService().getRequestDetails(reqA.getId(), owner.getId(), UserRole.MATERIAL_OWNER)
                .getStatus() == RequestStatus.ACCEPTED ? reqA.getId() : reqB.getId();
        registry.getMaterialRequestService().cancelRequest(acceptedId, owner.getId(), UserRole.MATERIAL_OWNER, null);

        Material restored = registry.getMaterialRepository().findById(material.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("500").compareTo(restored.getAvailableQuantity()));
        assertEquals(0, BigDecimal.ZERO.compareTo(restored.getReservedQuantity()));
    }

    @Test
    void adminUserSuspensionAndAuditLog() {
        User admin = createAdmin();
        UserDto user = registerUser("Test Collector", "testc@example.et", "INDIVIDUAL_COLLECTOR", "Hawassa");

        registry.getAdminService().updateUserStatus(user.getId(), AccountStatus.SUSPENDED, admin, "127.0.0.1");
        LoginRequest login = new LoginRequest();
        login.setEmail("testc@example.et");
        login.setPassword("RecyclePass1");
        assertThrows(ForbiddenException.class, () -> registry.getAuthService().login(login, "127.0.0.1"));

        var logs = registry.getAdminService().listAuditLogs(null, 1, 20);
        assertTrue(logs.getItems().stream().anyMatch(l -> "USER_STATUS_CHANGED".equals(l.getAction())));
    }

    @Test
    void circularEcosystemWorkflowsAndRbac() {
        User admin = createAdmin();
        UserDto owner = registerUser("Yohannes Owner", "yohannes@example.et", "MATERIAL_OWNER", "Addis Ababa");
        UserDto collector = registerUser("Tigist Collector", "tigist@example.et", "INDIVIDUAL_COLLECTOR", "Addis Ababa");
        UserDto companyUser = registerCompany("EthioGreen Plc", "ethiogreen@example.et", "TIN-EG-999");

        // Unverified company cannot publish wanted tender or create fleet
        long catId = registry.getCategoryRepository().findAll(true).get(0).getId();
        assertThrows(ForbiddenException.class, () -> registry.getEcosystemService().createWanted(
                companyUser.getId(), UserRole.RECYCLING_COMPANY,
                java.util.Map.of("categoryId", catId, "title", "Need PET", "description", "Monthly bales",
                        "city", "Addis Ababa", "requiredQuantity", 1000, "targetPrice", 35)));

        // Admin approves company
        registry.getAdminService().updateCompanyVerification(
                companyUser.getCompanyId(), VerificationStatus.VERIFIED, null, admin, "127.0.0.1");

        // Verified company manages branches, fleet, webhooks, and wanted tender
        var branch = registry.getEcosystemService().createBranch(companyUser.getId(), UserRole.RECYCLING_COMPANY,
                java.util.Map.of("branchName", "Akaki Kaliti MRF", "city", "Addis Ababa",
                        "address", "Industrial Park Rd 4", "intakeCapacityTons", 120));
        assertNotNull(branch.get("id"));

        var vehicle = registry.getEcosystemService().createFleetVehicle(companyUser.getId(), UserRole.RECYCLING_COMPANY,
                java.util.Map.of("vehicleName", "Isuzu Compactor 1", "plateNumber", "AA-3-44120",
                        "vehicleType", "COMPACTOR", "capacityKg", 5000));
        assertNotNull(vehicle.get("id"));

        var webhook = registry.getEcosystemService().createWebhook(companyUser.getId(), UserRole.RECYCLING_COMPANY,
                java.util.Map.of("targetUrl", "https://erp.ethiogreen.et/hooks", "eventType", "COLLECTION_COMPLETED"));
        assertNotNull(webhook.get("id"));

        var wanted = registry.getEcosystemService().createWanted(companyUser.getId(), UserRole.RECYCLING_COMPANY,
                java.util.Map.of("categoryId", catId, "title", "Bulk Clear PET Wanted",
                        "description", "Seeking clean sorted PET flakes/bottles", "city", "Addis Ababa",
                        "requiredQuantity", 1500, "targetPrice", 42, "frequency", "MONTHLY"));
        long wantedId = ((Number) wanted.get("id")).longValue();

        // Owner publishes material + Digital Resource Passport + responds to wanted tender
        Material mat = registry.getMaterialService().createMaterial(
                owner.getId(), UserRole.MATERIAL_OWNER, sampleMaterial(catId, "Sorted Clear PET Flakes", "600"));
        var passport = registry.getEcosystemService().upsertPassport(mat.getId(), owner.getId(), UserRole.MATERIAL_OWNER,
                java.util.Map.of("originSource", "Bole Bottling Plant", "compositionDetails", "98% Clear PET",
                        "contaminationLevel", "LOW", "deconstructabilityScore", 94, "hazardousFree", true));
        assertNotNull(passport.get("passport_code"));

        // Collector cannot overwrite another owner's Resource Passport
        assertThrows(ForbiddenException.class, () -> registry.getEcosystemService().upsertPassport(
                mat.getId(), collector.getId(), UserRole.INDIVIDUAL_COLLECTOR,
                java.util.Map.of("originSource", "Tamper")));

        var offer = registry.getEcosystemService().submitOfferToWanted(wantedId, owner.getId(), UserRole.MATERIAL_OWNER,
                java.util.Map.of("materialId", mat.getId(), "offeredQuantity", 600, "unitPrice", 43,
                        "message", "Ready at Bole warehouse"));
        long offerId = ((Number) offer.get("id")).longValue();
        var acceptedOffer = registry.getEcosystemService().respondOffer(offerId, companyUser.getId(), UserRole.RECYCLING_COMPANY, true);
        assertEquals("ACCEPTED", acceptedOffer.get("status"));

        // Watchlist, Saved Search Alerts, Benchmarks & Smart Matches
        registry.getEcosystemService().addToWatchlist(collector.getId(), mat.getId());
        assertEquals(1, registry.getEcosystemService().listWatchlist(collector.getId()).size());
        var savedSearch = registry.getEcosystemService().createSavedSearch(collector.getId(),
                java.util.Map.of("name", "Addis PET Watch", "keyword", "PET", "city", "Addis"));
        assertNotNull(savedSearch.get("id"));
        assertFalse(registry.getEcosystemService().listBenchmarks().isEmpty());
        assertFalse(registry.getEcosystemService().getSmartMatches(companyUser.getId(), UserRole.RECYCLING_COMPANY).isEmpty());

        // Request -> Counter-Offer -> Accept (auto creates E-Manifest) -> Ready -> Complete (auto issues ESG Impact + Eco-Points)
        RequestCreateDto reqDto = new RequestCreateDto();
        reqDto.setMaterialId(mat.getId());
        reqDto.setRequestedQuantity(new BigDecimal("250"));
        reqDto.setProposedPrice(new BigDecimal("10000"));
        reqDto.setRequestType("COLLECTION");
        MaterialRequest req = registry.getMaterialRequestService().createRequest(companyUser.getId(), UserRole.RECYCLING_COMPANY, reqDto);

        var counter = registry.getEcosystemService().createCounterOffer(req.getId(), owner.getId(), UserRole.MATERIAL_OWNER,
                java.util.Map.of("proposedPrice", 10750, "proposedQuantity", 250, "note", "Loaded on pallets"));
        long counterId = ((Number) counter.get("id")).longValue();
        var counterAccepted = registry.getEcosystemService().respondCounterOffer(counterId, companyUser.getId(), UserRole.RECYCLING_COMPANY, true);
        assertEquals("ACCEPTED", counterAccepted.get("status"));

        registry.getMaterialRequestService().acceptRequest(req.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null);
        assertFalse(registry.getEcosystemService().listMyManifests(companyUser.getId()).isEmpty());

        // Sign owner manifest & submit weighbridge ticket + admin verify
        registry.getEcosystemService().signOwnerManifest(req.getId(), owner.getId(), UserRole.MATERIAL_OWNER, "Signed at gate");
        var weighed = registry.getEcosystemService().recordWeighbridge(req.getId(), companyUser.getId(), UserRole.RECYCLING_COMPANY,
                java.util.Map.of("grossWeightKg", 265, "tareWeightKg", 15, "contaminationPercent", 2, "inspectionGrade", "GRADE_A"));
        assertEquals(0, new BigDecimal("250").compareTo(new BigDecimal(weighed.get("net_weight_kg").toString())));
        var verifiedManifest = registry.getEcosystemService().adminVerifyManifest(req.getId(), admin, "VERIFIED", "Audited OK", "127.0.0.1");
        assertEquals("VERIFIED", verifiedManifest.get("status"));

        registry.getMaterialRequestService().markReadyForCollection(req.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null);
        registry.getMaterialRequestService().completeCollection(req.getId(), owner.getId(), UserRole.MATERIAL_OWNER, null);

        // Verify Impact Certificate & Eco-Points generated for both owner and company
        var ownerImpact = registry.getEcosystemService().getMyImpact(owner.getId());
        var certs = (List<?>) ownerImpact.get("certificates");
        assertFalse(certs.isEmpty(), "Impact certificate should be issued on completion");
        assertFalse(registry.getEcosystemService().getLeaderboard().isEmpty());

        // Post-completion review + Admin featured toggle + Support ticket
        var txs = registry.getMaterialRequestService().getUserTransactions(companyUser.getId());
        var review = registry.getEcosystemService().submitReview(companyUser.getId(),
                java.util.Map.of("transactionId", txs.get(0).getId(), "rating", 5, "comment", "Clean baled PET"));
        assertEquals(5, ((Number) review.get("rating")).intValue());
        assertEquals(1, ((List<?>) registry.getEcosystemService().getUserReviews(owner.getId()).get("reviews")).size());

        registry.getEcosystemService().adminSetFeatured(mat.getId(), admin, true, "127.0.0.1");
        assertTrue(registry.getMaterialRepository().findById(mat.getId()).orElseThrow().isFeatured());

        var ticket = registry.getEcosystemService().createTicket(collector.getId(),
                java.util.Map.of("subject", "Scale calibration question", "category", "OPERATIONS", "priority", "MEDIUM",
                        "description", "How to log digital scale weight?"));
        var replied = registry.getEcosystemService().adminReplyTicket(((Number) ticket.get("id")).longValue(), admin,
                "RESOLVED", "Use the Manifests & Weighbridge workspace.", "127.0.0.1");
        assertEquals("RESOLVED", replied.get("status"));
    }

    @Test
    void emailVerificationTwoFactorContactAndSavedSearchAlerts() {
        User admin = createAdmin();
        UserDto collector = registerUser("Mekdes Collector", "mekdes@example.et", "INDIVIDUAL_COLLECTOR", "Addis Ababa");
        assertFalse(collector.isEmailVerified());

        // 2FA cannot be enabled before email verification
        assertThrows(ValidationException.class, () ->
                registry.getAuthService().toggleTwoFactor(collector.getId(), true, "127.0.0.1"));

        // Verify email via token stored directly for deterministic test verification
        String testVerifyToken = "test-email-verify-token-2026";
        String testCode = "482913";
        try {
            var md = java.security.MessageDigest.getInstance("SHA-256");
            String tokenHash = java.util.Base64.getEncoder().encodeToString(md.digest(testVerifyToken.getBytes(StandardCharsets.UTF_8)));
            String codeHash = java.util.Base64.getEncoder().encodeToString(md.digest(testCode.getBytes(StandardCharsets.UTF_8)));
            registry.getUserRepository().createEmailVerificationToken(
                    collector.getId(), tokenHash, codeHash, java.time.Instant.now().plusSeconds(3600));
        } catch (Exception ex) {
            fail(ex);
        }

        UserDto verified = registry.getAuthService().verifyEmail(null, "mekdes@example.et", testCode, "127.0.0.1");
        assertTrue(verified.isEmailVerified());

        // Now collector enables Email 2FA -> login issues challenge instead of direct auth
        UserDto with2fa = registry.getAuthService().toggleTwoFactor(collector.getId(), true, "127.0.0.1");
        assertTrue(with2fa.isTwoFactorEnabled());

        LoginRequest login = new LoginRequest();
        login.setEmail("mekdes@example.et");
        login.setPassword("RecyclePass1");
        UserDto challenge = registry.getAuthService().login(login, "127.0.0.1");
        assertTrue(challenge.isTwoFactorRequired());
        assertNotNull(challenge.getChallengeToken());

        // Invalid 6-digit 2FA OTP must fail
        assertThrows(UnauthorizedException.class, () ->
                registry.getAuthService().verifyTwoFactor(challenge.getChallengeToken(), "000000", "127.0.0.1"));

        // Email preference toggle
        UserDto prefOff = registry.getAuthService().updateEmailPreferences(collector.getId(), false);
        assertFalse(prefOff.isEmailNotificationsEnabled());
        registry.getAuthService().updateEmailPreferences(collector.getId(), true);

        // Saved search alert triggers notification & email log when matching material is posted
        long catId = registry.getCategoryRepository().findAll(true).get(0).getId();
        registry.getEcosystemService().createSavedSearch(collector.getId(),
                java.util.Map.of("name", "Addis PET Alert", "keyword", "Crystal PET", "categoryId", catId, "city", "Addis Ababa"));
        UserDto owner = registerUser("Bereket Owner", "bereket@example.et", "MATERIAL_OWNER", "Addis Ababa");
        registry.getMaterialService().createMaterial(owner.getId(), UserRole.MATERIAL_OWNER,
                sampleMaterial(catId, "Crystal PET Bales", "400"));

        var collectorNotifs = registry.getNotificationService().getUserNotifications(collector.getId(), 10);
        assertTrue(((Number) collectorNotifs.get("unreadCount")).longValue() >= 1L);

        // Contact form persistence & reply + email logs created
        var savedContact = registry.getContactAndEmailRepository().createContactMessage(
                "Hana Guest", "hana@example.et", "+251911778899",
                "Bulk pickup inquiry", "PARTNERSHIP", "Need weekly cardboard pickup.", null);
        long contactId = ((Number) savedContact.get("id")).longValue();
        var repliedContact = registry.getContactAndEmailRepository().replyContactMessage(
                contactId, "REPLIED", "We will schedule pickup.", admin.getId());
        assertEquals("REPLIED", repliedContact.get("status"));
        registry.getEmailService().sendContactFormEmails(
                contactId, "Hana Guest", "hana@example.et", "+251911778899",
                "PARTNERSHIP", "Bulk pickup inquiry", "Need weekly cardboard pickup.");

        assertFalse(registry.getContactAndEmailRepository().listEmailLogs(20).isEmpty());
    }

    @Test
    void adminFullUserCrudBulkAndSecurityControls() {
        User admin = createAdmin();

        // 1. Admin creates a Material Owner user (auto-generated password + verified email)
        UserDto createdOwner = registry.getAdminService().createUserByAdmin(
                java.util.Map.of(
                        "fullName", "Sara Tesfaye",
                        "email", "sara@example.et",
                        "role", "MATERIAL_OWNER",
                        "city", "Hawassa",
                        "phone", "+251911445566",
                        "emailVerified", true,
                        "sendWelcomeEmail", true
                ),
                admin,
                "127.0.0.1"
        );
        assertEquals("Sara Tesfaye", createdOwner.getFullName());
        assertTrue(createdOwner.isEmailVerified());

        // Duplicate email must fail with 409
        assertThrows(ConflictException.class, () -> registry.getAdminService().createUserByAdmin(
                java.util.Map.of("fullName", "Dup", "email", "sara@example.et", "role", "MATERIAL_OWNER", "city", "Hawassa"),
                admin, "127.0.0.1"));

        // 2. Inspect full user details & activity summary
        var details = registry.getAdminService().getUserFullDetails(createdOwner.getId());
        assertNotNull(details.get("activitySummary"));

        // 3. Edit user role & location + verify safety check against self-demotion
        UserDto updated = registry.getAdminService().updateUserByAdmin(
                createdOwner.getId(),
                java.util.Map.of(
                        "fullName", "Sara Updated",
                        "email", "sara@example.et",
                        "role", "INDIVIDUAL_COLLECTOR",
                        "accountStatus", "ACTIVE",
                        "city", "Adama",
                        "emailVerified", false,
                        "twoFactorEnabled", false
                ),
                admin,
                "127.0.0.1"
        );
        assertEquals(UserRole.INDIVIDUAL_COLLECTOR, updated.getRole());
        assertEquals("Adama", updated.getCity());
        assertFalse(updated.isEmailVerified());

        assertThrows(com.recycleconnect.exceptions.BadRequestException.class, () ->
                registry.getAdminService().deleteUserByAdmin(admin.getId(), admin, "127.0.0.1"));

        // 4. Verify email, toggle 2FA, reset password, and send direct email
        UserDto verified = registry.getAdminService().adminSetEmailVerified(createdOwner.getId(), true, admin, "127.0.0.1");
        assertTrue(verified.isEmailVerified());
        UserDto with2fa = registry.getAdminService().adminSetTwoFactor(createdOwner.getId(), true, admin, "127.0.0.1");
        assertTrue(with2fa.isTwoFactorEnabled());

        registry.getAdminService().adminResetUserPassword(createdOwner.getId(), "SET_PASSWORD", "ResetPass99", admin, "127.0.0.1");
        User reloaded = registry.getUserRepository().findById(createdOwner.getId()).orElseThrow();
        assertTrue(PasswordUtil.verify("ResetPass99", reloaded.getPasswordHash()));

        registry.getAdminService().adminSendDirectEmailToUser(
                createdOwner.getId(), "Verification Reminder", "Please check your pickup hub.", admin, "127.0.0.1");

        // 5. Bulk disable 2FA & delete cleanly
        var bulkRes = registry.getAdminService().bulkUserAction(
                List.of(createdOwner.getId(), admin.getId()), "SUSPEND", admin, "127.0.0.1");
        assertEquals(1, bulkRes.get("processedCount"));
        assertEquals(1, bulkRes.get("skippedCount"));

        registry.getAdminService().deleteUserByAdmin(createdOwner.getId(), admin, "127.0.0.1");
        assertTrue(registry.getUserRepository().findById(createdOwner.getId()).isEmpty());
    }

    private UserDto registerUser(String name, String email, String role, String city) {
        RegisterRequest req = new RegisterRequest();
        req.setFullName(name);
        req.setEmail(email);
        req.setPassword("RecyclePass1");
        req.setRole(role);
        req.setCity(city);
        return registry.getAuthService().register(req, "127.0.0.1");
    }

    private UserDto registerCompany(String companyName, String email, String regNo) {
        RegisterRequest req = new RegisterRequest();
        req.setFullName(companyName + " Rep");
        req.setEmail(email);
        req.setPassword("RecyclePass1");
        req.setRole("RECYCLING_COMPANY");
        req.setPhone("+251911000111");
        req.setCity("Addis Ababa");
        req.setCompanyName(companyName);
        req.setRegistrationNumber(regNo);
        req.setBusinessAddress("Industrial Zone");
        return registry.getAuthService().register(req, "127.0.0.1");
    }

    private User createAdmin() {
        User admin = new User();
        admin.setRole(UserRole.ADMIN);
        admin.setFullName("Platform Admin");
        admin.setEmail("admin@recycleconnect.et");
        admin.setPasswordHash(PasswordUtil.hash("AdminPass2026"));
        admin.setCity("Addis Ababa");
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(true);
        return registry.getUserRepository().create(admin);
    }

    private MaterialCreateRequest sampleMaterial(long categoryId, String title, String qty) {
        MaterialCreateRequest m = new MaterialCreateRequest();
        m.setCategoryId(categoryId);
        m.setTitle(title);
        m.setDescription("Sorted industrial grade recyclable material ready for pickup.");
        m.setQuantity(new BigDecimal(qty));
        m.setUnit("kg");
        m.setQuality("HIGH");
        m.setCondition("CLEAN");
        m.setPricingType("FIXED_PRICE");
        m.setExpectedPrice(new BigDecimal("45.00"));
        m.setCurrency("ETB");
        m.setCity("Addis Ababa");
        return m;
    }
}
