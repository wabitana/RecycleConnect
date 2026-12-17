package com.recycleconnect.dto;

import java.util.List;
import java.util.Map;

public class AdminDashboardDto {
    private long totalUsers;
    private long materialOwners;
    private long individualCollectors;
    private long totalCompanies;
    private long verifiedCompanies;
    private long pendingCompanyVerifications;
    private long totalMaterials;
    private long availableMaterials;
    private long pendingRequests;
    private long completedCollections;
    private double totalRecycledQuantity;
    private List<Map<String, Object>> materialsByCategory;
    private List<Map<String, Object>> materialsByLocation;
    private List<Map<String, Object>> monthlyGrowth;
    private List<Map<String, Object>> requestsByStatus;
    private List<Map<String, Object>> recentActivity;

    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

    public long getMaterialOwners() { return materialOwners; }
    public void setMaterialOwners(long materialOwners) { this.materialOwners = materialOwners; }

    public long getIndividualCollectors() { return individualCollectors; }
    public void setIndividualCollectors(long individualCollectors) { this.individualCollectors = individualCollectors; }

    public long getTotalCompanies() { return totalCompanies; }
    public void setTotalCompanies(long totalCompanies) { this.totalCompanies = totalCompanies; }

    public long getVerifiedCompanies() { return verifiedCompanies; }
    public void setVerifiedCompanies(long verifiedCompanies) { this.verifiedCompanies = verifiedCompanies; }

    public long getPendingCompanyVerifications() { return pendingCompanyVerifications; }
    public void setPendingCompanyVerifications(long pendingCompanyVerifications) { this.pendingCompanyVerifications = pendingCompanyVerifications; }

    public long getTotalMaterials() { return totalMaterials; }
    public void setTotalMaterials(long totalMaterials) { this.totalMaterials = totalMaterials; }

    public long getAvailableMaterials() { return availableMaterials; }
    public void setAvailableMaterials(long availableMaterials) { this.availableMaterials = availableMaterials; }

    public long getPendingRequests() { return pendingRequests; }
    public void setPendingRequests(long pendingRequests) { this.pendingRequests = pendingRequests; }

    public long getCompletedCollections() { return completedCollections; }
    public void setCompletedCollections(long completedCollections) { this.completedCollections = completedCollections; }

    public double getTotalRecycledQuantity() { return totalRecycledQuantity; }
    public void setTotalRecycledQuantity(double totalRecycledQuantity) { this.totalRecycledQuantity = totalRecycledQuantity; }

    public List<Map<String, Object>> getMaterialsByCategory() { return materialsByCategory; }
    public void setMaterialsByCategory(List<Map<String, Object>> materialsByCategory) { this.materialsByCategory = materialsByCategory; }

    public List<Map<String, Object>> getMaterialsByLocation() { return materialsByLocation; }
    public void setMaterialsByLocation(List<Map<String, Object>> materialsByLocation) { this.materialsByLocation = materialsByLocation; }

    public List<Map<String, Object>> getMonthlyGrowth() { return monthlyGrowth; }
    public void setMonthlyGrowth(List<Map<String, Object>> monthlyGrowth) { this.monthlyGrowth = monthlyGrowth; }

    public List<Map<String, Object>> getRequestsByStatus() { return requestsByStatus; }
    public void setRequestsByStatus(List<Map<String, Object>> requestsByStatus) { this.requestsByStatus = requestsByStatus; }

    public List<Map<String, Object>> getRecentActivity() { return recentActivity; }
    public void setRecentActivity(List<Map<String, Object>> recentActivity) { this.recentActivity = recentActivity; }
}
