package com.recycleconnect.dto;

import java.math.BigDecimal;

public class MaterialFilter {
    private String search;
    private Long categoryId;
    private String city;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private BigDecimal minQuantity;
    private String quality;
    private String availabilityStatus;
    private String pricingType;
    private Boolean featured;
    private String sortBy = "newest";
    private int page = 1;
    private int pageSize = 12;

    public String getSearch() { return search; }
    public void setSearch(String search) { this.search = search; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public BigDecimal getMinPrice() { return minPrice; }
    public void setMinPrice(BigDecimal minPrice) { this.minPrice = minPrice; }

    public BigDecimal getMaxPrice() { return maxPrice; }
    public void setMaxPrice(BigDecimal maxPrice) { this.maxPrice = maxPrice; }

    public BigDecimal getMinQuantity() { return minQuantity; }
    public void setMinQuantity(BigDecimal minQuantity) { this.minQuantity = minQuantity; }

    public String getQuality() { return quality; }
    public void setQuality(String quality) { this.quality = quality; }

    public String getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(String availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public String getPricingType() { return pricingType; }
    public void setPricingType(String pricingType) { this.pricingType = pricingType; }

    public Boolean getFeatured() { return featured; }
    public void setFeatured(Boolean featured) { this.featured = featured; }

    public String getSortBy() { return sortBy; }
    public void setSortBy(String sortBy) { this.sortBy = sortBy; }

    public int getPage() { return Math.max(1, page); }
    public void setPage(int page) { this.page = Math.max(1, page); }

    public int getPageSize() { return Math.min(50, Math.max(1, pageSize)); }
    public void setPageSize(int pageSize) { this.pageSize = Math.min(50, Math.max(1, pageSize)); }
}
