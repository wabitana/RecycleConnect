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
