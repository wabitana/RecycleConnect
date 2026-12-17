package com.recycleconnect.models;

import com.recycleconnect.enums.MaterialAvailability;
import com.recycleconnect.enums.MaterialCondition;
import com.recycleconnect.enums.MaterialQuality;
import com.recycleconnect.enums.PricingType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class Material {
    private Long id;
    private Long ownerId;
    private String ownerName;
    private String ownerCity;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String description;
    private BigDecimal quantity;
    private BigDecimal availableQuantity;
    private BigDecimal reservedQuantity;
    private String unit;
    private MaterialQuality quality;
    private MaterialCondition condition;
    private PricingType pricingType;
    private BigDecimal expectedPrice;
    private String currency;
    private String city;
    private String region;
    private String country;
    private String addressDetails;
    private String collectionInstructions;
    private MaterialAvailability availabilityStatus;
    private boolean featured;
    private long viewCount;
    private Instant createdAt;
    private Instant updatedAt;
    private List<MaterialImage> images;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getOwnerCity() { return ownerCity; }
    public void setOwnerCity(String ownerCity) { this.ownerCity = ownerCity; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public BigDecimal getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(BigDecimal availableQuantity) { this.availableQuantity = availableQuantity; }

    public BigDecimal getReservedQuantity() { return reservedQuantity; }
    public void setReservedQuantity(BigDecimal reservedQuantity) { this.reservedQuantity = reservedQuantity; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public MaterialQuality getQuality() { return quality; }
    public void setQuality(MaterialQuality quality) { this.quality = quality; }

    public MaterialCondition getCondition() { return condition; }
    public void setCondition(MaterialCondition condition) { this.condition = condition; }

    public PricingType getPricingType() { return pricingType; }
    public void setPricingType(PricingType pricingType) { this.pricingType = pricingType; }

    public BigDecimal getExpectedPrice() { return expectedPrice; }
    public void setExpectedPrice(BigDecimal expectedPrice) { this.expectedPrice = expectedPrice; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getAddressDetails() { return addressDetails; }
    public void setAddressDetails(String addressDetails) { this.addressDetails = addressDetails; }

    public String getCollectionInstructions() { return collectionInstructions; }
    public void setCollectionInstructions(String collectionInstructions) { this.collectionInstructions = collectionInstructions; }

    public MaterialAvailability getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(MaterialAvailability availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }

    public long getViewCount() { return viewCount; }
    public void setViewCount(long viewCount) { this.viewCount = viewCount; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public List<MaterialImage> getImages() { return images; }
    public void setImages(List<MaterialImage> images) { this.images = images; }
}
