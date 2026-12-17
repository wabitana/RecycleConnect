package com.recycleconnect.config;

import com.recycleconnect.dto.MaterialCreateRequest;
import com.recycleconnect.dto.RegisterRequest;
import com.recycleconnect.dto.UserDto;
import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.models.MaterialCategory;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;

public final class DevDataSeeder {
    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private DevDataSeeder() {
    }

    public static void bootstrapAdminIfConfigured(ServiceRegistry registry) {
        AppConfig cfg = registry.getAppConfig();
        String adminPassword = cfg.getAdminBootstrapPassword();
        if (adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        String adminEmail = cfg.getAdminBootstrapEmail().trim().toLowerCase();
        if (registry.getUserRepository().findByEmail(adminEmail).isPresent()) {
            return;
        }
        User admin = new User();
        admin.setRole(UserRole.ADMIN);
        admin.setFullName(cfg.getAdminBootstrapName());
        admin.setEmail(adminEmail);
        admin.setPasswordHash(PasswordUtil.hash(adminPassword));
        admin.setCity("Addis Ababa");
        admin.setRegion("Addis Ababa");
        admin.setCountry("Ethiopia");
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(true);
        registry.getUserRepository().create(admin);
        log.info("Provisioned bootstrap administrator account: {}", adminEmail);
    }

    public static void seedDevelopmentDemoDataIfEnabled(ServiceRegistry registry) {
        if (!registry.getAppConfig().isSeedDemoData()) {
            return;
        }
        if (registry.getUserRepository().countByRole(UserRole.MATERIAL_OWNER) > 0) {
            return;
        }

        String demoPass = System.getenv("DEMO_ACCOUNT_PASSWORD");
        if (demoPass == null || demoPass.isBlank()) {
            demoPass = "RecycleDemo@2026";
        }

        log.info("Seeding clearly labeled development demo data (APP_ENV=development, SEED_DEMO_DATA=true)");

        RegisterRequest ownerReq = new RegisterRequest();
        ownerReq.setFullName("Abebe Bikila (Demo Owner)");
        ownerReq.setEmail("owner.demo@recycleconnect.et");
        ownerReq.setPassword(demoPass);
        ownerReq.setRole("MATERIAL_OWNER");
        ownerReq.setPhone("+251911223344");
        ownerReq.setCity("Addis Ababa");
        ownerReq.setRegion("Bole Sub-City");
        ownerReq.setCountry("Ethiopia");
        UserDto owner = registry.getAuthService().register(ownerReq, "127.0.0.1");

        RegisterRequest collectorReq = new RegisterRequest();
        collectorReq.setFullName("Tigist Alemu (Demo Collector)");
        collectorReq.setEmail("collector.demo@recycleconnect.et");
        collectorReq.setPassword(demoPass);
        collectorReq.setRole("INDIVIDUAL_COLLECTOR");
        collectorReq.setPhone("+251922334455");
        collectorReq.setCity("Adama");
        collectorReq.setRegion("Oromia");
        collectorReq.setCountry("Ethiopia");
        registry.getAuthService().register(collectorReq, "127.0.0.1");

        RegisterRequest companyReq = new RegisterRequest();
        companyReq.setFullName("Dawit Mekonnen (Demo Company Rep)");
        companyReq.setEmail("company.demo@recycleconnect.et");
        companyReq.setPassword(demoPass);
        companyReq.setRole("RECYCLING_COMPANY");
        companyReq.setPhone("+251933445566");
        companyReq.setCity("Addis Ababa");
        companyReq.setRegion("Akaki Kality");
        companyReq.setCountry("Ethiopia");
        companyReq.setCompanyName("EthioGreen Polymers PLC (Demo)");
        companyReq.setRegistrationNumber("ET-TIN-0098123");
        companyReq.setBusinessAddress("Akaki Kality Industrial Zone, Plot 14");
        companyReq.setCompanyDescription("Certified PET and HDPE recycling processor serving Ethiopia.");
        UserDto companyUser = registry.getAuthService().register(companyReq, "127.0.0.1");
        if (companyUser.getCompanyId() != null) {
            registry.getCompanyRepository().updateVerificationStatus(
                    companyUser.getCompanyId(), VerificationStatus.VERIFIED, "Verified demo company", owner.getId());
        }

        List<MaterialCategory> categories = registry.getCategoryRepository().findAll(true);
        if (!categories.isEmpty()) {
            long plasticId = findCat(categories, "plastic");
            long paperId = findCat(categories, "paper-and-cardboard");
            long metalId = findCat(categories, "metal");
            long ewasteId = findCat(categories, "electronic-waste");

            createSampleMaterial(registry, owner.getId(), plasticId,
                    "Sorted Clear PET Plastic Bottles (Baled)",
                    "Clean post-consumer clear PET bottles collected from hospitality partners in Bole, sorted and compressed into 50kg bales.",
                    new BigDecimal("850"), "kg", "HIGH", "BALED", "FIXED_PRICE", new BigDecimal("42.50"), "Addis Ababa", "Bole");

            createSampleMaterial(registry, owner.getId(), paperId,
                    "Corrugated Cardboard Cartons",
                    "Dry, flattened corrugated shipping boxes from retail warehouse operations. Ready for pickup.",
                    new BigDecimal("1200"), "kg", "MEDIUM", "SORTED", "NEGOTIABLE", new BigDecimal("18.00"), "Adama", "Oromia");

            createSampleMaterial(registry, owner.getId(), metalId,
                    "Crushed Aluminum Beverage Cans",
                    "Sorted aluminum cans free of steel contaminants. Ideal for smelting plants.",
                    new BigDecimal("400"), "kg", "INDUSTRIAL_GRADE", "CLEAN", "FIXED_PRICE", new BigDecimal("145.00"), "Hawassa", "Sidama");

            createSampleMaterial(registry, owner.getId(), ewasteId,
                    "Decommissioned Office IT Equipment",
                    "Retired desktop power supplies, motherboards, and copper cabling from corporate office upgrade.",
                    new BigDecimal("150"), "kg", "MIXED", "UNSORTED", "FREE", BigDecimal.ZERO, "Dire Dawa", "Dire Dawa");
        }
    }

    private static long findCat(List<MaterialCategory> cats, String slug) {
        return cats.stream().filter(c -> slug.equals(c.getSlug())).findFirst().map(MaterialCategory::getId).orElse(cats.get(0).getId());
    }

    private static void createSampleMaterial(ServiceRegistry registry, long ownerId, long catId, String title, String desc,
                                             BigDecimal qty, String unit, String quality, String condition,
                                             String pricingType, BigDecimal price, String city, String region) {
        MaterialCreateRequest req = new MaterialCreateRequest();
        req.setCategoryId(catId);
        req.setTitle(title);
        req.setDescription(desc);
        req.setQuantity(qty);
        req.setUnit(unit);
        req.setQuality(quality);
        req.setCondition(condition);
        req.setPricingType(pricingType);
        req.setExpectedPrice(price);
        req.setCurrency("ETB");
        req.setCity(city);
        req.setRegion(region);
        req.setCountry("Ethiopia");
        req.setCollectionInstructions("Pickup available Monday to Saturday, 8:30 AM - 4:30 PM EAT.");
        registry.getMaterialService().createMaterial(ownerId, UserRole.MATERIAL_OWNER, req);
    }
}
