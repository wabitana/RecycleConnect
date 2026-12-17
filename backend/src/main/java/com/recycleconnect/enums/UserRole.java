package com.recycleconnect.enums;

public enum UserRole {
    MATERIAL_OWNER,
    INDIVIDUAL_COLLECTOR,
    RECYCLING_COMPANY,
    ADMIN;

    public static UserRole fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return UserRole.valueOf(value.trim().toUpperCase());
    }
}
