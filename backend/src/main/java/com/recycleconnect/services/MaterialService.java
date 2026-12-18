package com.recycleconnect.services;

import com.recycleconnect.dto.MaterialCreateRequest;
import com.recycleconnect.dto.MaterialFilter;
import com.recycleconnect.dto.PagedResponse;
import com.recycleconnect.enums.MaterialAvailability;
import com.recycleconnect.enums.MaterialCondition;
import com.recycleconnect.enums.MaterialQuality;
import com.recycleconnect.enums.PricingType;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.exceptions.ConflictException;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.exceptions.ValidationException;
import com.recycleconnect.models.Material;
import com.recycleconnect.models.MaterialCategory;
import com.recycleconnect.models.MaterialImage;
import com.recycleconnect.repositories.ContactAndEmailRepository;
import com.recycleconnect.repositories.MaterialCategoryRepository;
import com.recycleconnect.repositories.MaterialRepository;
import com.recycleconnect.utils.FileStorageService;
import com.recycleconnect.validators.InputValidator;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MaterialService {
    private final MaterialRepository materialRepository;
    private final MaterialCategoryRepository categoryRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final ContactAndEmailRepository contactAndEmailRepository;
    private final EmailService emailService;

    public MaterialService(MaterialRepository materialRepository, MaterialCategoryRepository categoryRepository,
                           FileStorageService fileStorageService) {
        this(materialRepository, categoryRepository, fileStorageService, null, null, null);
    }

    public MaterialService(MaterialRepository materialRepository, MaterialCategoryRepository categoryRepository,
                           FileStorageService fileStorageService, NotificationService notificationService,
                           ContactAndEmailRepository contactAndEmailRepository, EmailService emailService) {
        this.materialRepository = materialRepository;
        this.categoryRepository = categoryRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.contactAndEmailRepository = contactAndEmailRepository;
        this.emailService = emailService;
    }

    public List<MaterialCategory> getCategories(boolean activeOnly) {
        return categoryRepository.findAll(activeOnly);
    }

    public PagedResponse<Material> searchPublicMaterials(MaterialFilter filter) {
        List<Material> items = materialRepository.search(filter, false);
        long total = materialRepository.count(filter, false);
        return new PagedResponse<>(items, filter.getPage(), filter.getPageSize(), total);
    }

    public PagedResponse<Material> getOwnerListings(long ownerId, int page, int pageSize) {
        List<Material> items = materialRepository.findByOwner(ownerId, page, pageSize);
        long total = materialRepository.countByOwner(ownerId);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public Material getMaterialDetails(long id, Long actorId, UserRole actorRole, boolean incrementView) {
        Material m = materialRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Material listing not found"));
        boolean isOwnerOrAdmin = actorId != null && (m.getOwnerId().equals(actorId) || actorRole == UserRole.ADMIN);
        if ((m.getAvailabilityStatus() == MaterialAvailability.REMOVED || m.getAvailabilityStatus() == MaterialAvailability.INACTIVE)
                && !isOwnerOrAdmin) {
            throw new NotFoundException("Material listing not found");
        }
        if (incrementView) {
            materialRepository.incrementViewCount(id);
        }
        return m;
    }

    public Material createMaterial(long ownerId, UserRole actorRole, MaterialCreateRequest req) {
        if (actorRole != UserRole.MATERIAL_OWNER && actorRole != UserRole.ADMIN) {
            throw new ForbiddenException("Only material owners can publish material listings");
        }
        ValidatedMaterialFields validated = validateRequest(req, true);
        Material m = new Material();
        m.setOwnerId(ownerId);
        m.setCategoryId(validated.categoryId());
        m.setTitle(req.getTitle().trim());
        m.setDescription(req.getDescription().trim());
        m.setQuantity(req.getQuantity());
        m.setAvailableQuantity(req.getQuantity());
        m.setReservedQuantity(BigDecimal.ZERO);
        m.setUnit(req.getUnit().trim());
        m.setQuality(validated.quality());
        m.setCondition(validated.condition());
        m.setPricingType(validated.pricingType());
        m.setExpectedPrice(validated.expectedPrice());
        m.setCurrency(validated.currency());
        m.setCity(req.getCity().trim());
        m.setRegion(InputValidator.clean(req.getRegion()));
        m.setCountry(req.getCountry() != null && !req.getCountry().isBlank() ? req.getCountry().trim() : "Ethiopia");
        m.setAddressDetails(InputValidator.clean(req.getAddressDetails()));
        m.setCollectionInstructions(InputValidator.clean(req.getCollectionInstructions()));
        m.setAvailabilityStatus(MaterialAvailability.AVAILABLE);
        m.setFeatured(false);
        Material created = materialRepository.create(m);
        if (emailService != null) {
            emailService.sendMaterialPostedEmail(
                    ownerId,
                    created.getId(),
                    created.getTitle(),
                    created.getCity(),
                    created.getQuantity() + " " + created.getUnit()
            );
        }
        if (notificationService != null && contactAndEmailRepository != null) {
            List<Map<String, Object>> matches = contactAndEmailRepository.findMatchingSavedSearchSubscribers(
                    created.getCategoryId(),
                    created.getCity(),
                    created.getTitle(),
                    created.getDescription(),
                    created.getExpectedPrice(),
                    created.getQuantity(),
                    ownerId
            );
            Set<Long> alertedUsers = new HashSet<>();
            for (Map<String, Object> match : matches) {
                long subscriberId = ((Number) match.get("user_id")).longValue();
                if (!alertedUsers.add(subscriberId)) {
                    continue;
                }
                String alertName = match.get("name") != null ? match.get("name").toString() : "Saved Search";
                notificationService.notify(
                        subscriberId,
                        "SAVED_SEARCH_MATCH",
                        "New match for \"" + alertName + "\": " + created.getTitle(),
                        "A new " + created.getQuantity() + " " + created.getUnit() + " listing in "
                                + created.getCity() + " matches your saved search alert.",
                        "MATERIAL",
                        created.getId()
                );
            }
        }
        return created;
    }

    public Material updateMaterial(long materialId, long actorId, UserRole actorRole, MaterialCreateRequest req) {
        Material existing = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material listing not found"));
        if (!existing.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
            throw new ForbiddenException("You do not have permission to edit this listing");
        }
        if (existing.getAvailabilityStatus() == MaterialAvailability.REMOVED) {
            throw new ConflictException("Removed material listings cannot be edited");
        }

        ValidatedMaterialFields validated = validateRequest(req, false);
        BigDecimal reserved = existing.getReservedQuantity() != null ? existing.getReservedQuantity() : BigDecimal.ZERO;
        if (req.getQuantity().compareTo(reserved) < 0) {
            throw new ValidationException("Total quantity cannot be less than already reserved quantity (" + reserved + ")",
                    Map.of("quantity", "Must be at least reserved quantity (" + reserved + ")"));
        }

        BigDecimal newAvailable = req.getQuantity().subtract(reserved);
        MaterialAvailability nextStatus = existing.getAvailabilityStatus();
        if (req.getAvailabilityStatus() != null && !req.getAvailabilityStatus().isBlank()) {
            MaterialAvailability requestedStatus = InputValidator.parseEnum(
                    new LinkedHashMap<>(), "availabilityStatus", req.getAvailabilityStatus(),
                    MaterialAvailability.class, "Availability status");
            if (requestedStatus == MaterialAvailability.INACTIVE && reserved.compareTo(BigDecimal.ZERO) > 0) {
                throw new ConflictException("Cannot deactivate listing while quantities are actively reserved");
            }
            if (requestedStatus == MaterialAvailability.INACTIVE || requestedStatus == MaterialAvailability.AVAILABLE) {
                nextStatus = requestedStatus;
            }
        }
        if (nextStatus != MaterialAvailability.INACTIVE) {
            if (newAvailable.compareTo(BigDecimal.ZERO) == 0 && reserved.compareTo(BigDecimal.ZERO) > 0) {
                nextStatus = MaterialAvailability.RESERVED;
            } else if (reserved.compareTo(BigDecimal.ZERO) > 0) {
                nextStatus = MaterialAvailability.PARTIALLY_RESERVED;
            } else {
                nextStatus = MaterialAvailability.AVAILABLE;
            }
        }

        existing.setCategoryId(validated.categoryId());
        existing.setTitle(req.getTitle().trim());
        existing.setDescription(req.getDescription().trim());
        existing.setQuantity(req.getQuantity());
        existing.setAvailableQuantity(newAvailable);
        existing.setUnit(req.getUnit().trim());
        existing.setQuality(validated.quality());
        existing.setCondition(validated.condition());
        existing.setPricingType(validated.pricingType());
        existing.setExpectedPrice(validated.expectedPrice());
        existing.setCurrency(validated.currency());
        existing.setCity(req.getCity().trim());
        existing.setRegion(InputValidator.clean(req.getRegion()));
        existing.setCountry(req.getCountry() != null && !req.getCountry().isBlank() ? req.getCountry().trim() : "Ethiopia");
        existing.setAddressDetails(InputValidator.clean(req.getAddressDetails()));
        existing.setCollectionInstructions(InputValidator.clean(req.getCollectionInstructions()));
        existing.setAvailabilityStatus(nextStatus);

        materialRepository.update(existing);
        return materialRepository.findById(materialId).orElseThrow();
    }

    public void deleteMaterial(long materialId, long actorId, UserRole actorRole) {
        Material existing = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material listing not found"));
        if (!existing.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
            throw new ForbiddenException("You do not have permission to delete this listing");
        }
        if (existing.getReservedQuantity() != null && existing.getReservedQuantity().compareTo(BigDecimal.ZERO) > 0) {
            throw new ConflictException("Cannot remove a listing with active reserved requests");
        }
        materialRepository.updateStatus(materialId, MaterialAvailability.REMOVED);
    }

    public MaterialImage addImage(long materialId, long actorId, UserRole actorRole, String originalFilename,
                                  String contentType, long size, InputStream data, boolean primary) {
        Material existing = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material listing not found"));
        if (!existing.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
            throw new ForbiddenException("You do not have permission to upload images for this listing");
        }
        InputValidator.validateImageContentType(contentType);
        FileStorageService.StoredFile stored = fileStorageService.save("materials", originalFilename, contentType, size, data);

        MaterialImage img = new MaterialImage();
        img.setMaterialId(materialId);
        img.setOriginalFilename(stored.originalFilename());
        img.setStoredFilename(stored.storedFilename());
        img.setContentType(stored.contentType());
        img.setFileSize(stored.size());
        img.setStorageProvider(stored.provider());
        boolean makePrimary = primary || (existing.getImages() == null || existing.getImages().isEmpty());
        img.setPrimary(makePrimary);
        img.setSortOrder(existing.getImages() != null ? existing.getImages().size() : 0);
        return materialRepository.addImage(img);
    }

    public void deleteImage(long materialId, long imageId, long actorId, UserRole actorRole) {
        Material existing = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material listing not found"));
        if (!existing.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
            throw new ForbiddenException("You do not have permission to delete this image");
        }
        MaterialImage img = materialRepository.findImageById(imageId)
                .orElseThrow(() -> new NotFoundException("Material image not found"));
        if (!img.getMaterialId().equals(materialId)) {
            throw new ForbiddenException("Image does not belong to this material");
        }
        materialRepository.deleteImage(imageId);
        fileStorageService.delete("materials", img.getStoredFilename());
    }

    private ValidatedMaterialFields validateRequest(MaterialCreateRequest req, boolean requireActiveCategory) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (req.getCategoryId() == null) {
            errors.put("categoryId", "Material category is required");
        } else {
            var cat = categoryRepository.findById(req.getCategoryId()).orElse(null);
            if (cat == null) {
                errors.put("categoryId", "Selected material category does not exist");
            } else if (requireActiveCategory && !cat.isActive()) {
                errors.put("categoryId", "Selected material category is currently inactive");
            }
        }
        InputValidator.requireNonBlank(errors, "title", req.getTitle(), "Material title", 200);
        InputValidator.requireNonBlank(errors, "description", req.getDescription(), "Description", 4000);
        InputValidator.validatePositiveAmount(errors, "quantity", req.getQuantity(), "Quantity");
        InputValidator.requireNonBlank(errors, "unit", req.getUnit(), "Measurement unit", 40);
        InputValidator.requireNonBlank(errors, "city", req.getCity(), "City", 100);

        MaterialQuality quality = InputValidator.parseEnum(errors, "quality", req.getQuality(), MaterialQuality.class, "Quality");
        MaterialCondition condition = InputValidator.parseEnum(errors, "condition", req.getCondition(), MaterialCondition.class, "Condition");
        PricingType pricingType = InputValidator.parseEnum(errors, "pricingType", req.getPricingType(), PricingType.class, "Pricing type");

        BigDecimal expectedPrice = req.getExpectedPrice() != null ? req.getExpectedPrice() : BigDecimal.ZERO;
        if (pricingType == PricingType.FREE) {
            expectedPrice = BigDecimal.ZERO;
        } else {
            InputValidator.validateNonNegativeAmount(errors, "expectedPrice", expectedPrice, "Expected price");
        }
        InputValidator.throwIfHasErrors(errors);
        String currency = InputValidator.normalizeCurrency(req.getCurrency());
        return new ValidatedMaterialFields(req.getCategoryId(), quality, condition, pricingType, expectedPrice, currency);
    }

    private record ValidatedMaterialFields(
            Long categoryId,
            MaterialQuality quality,
            MaterialCondition condition,
            PricingType pricingType,
            BigDecimal expectedPrice,
            String currency
    ) {
    }
}
