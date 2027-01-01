package com.smartfoodwaste.model;

import java.util.List;

/**
 * Supported user roles in Smart Food Waste Reducer.
 */
public enum Role {
    ADMIN("Admin", "Administrator"),
    REGULAR_USER("REGULAR_USER", "Regular User"),
    FOOD_DONOR("FOOD_DONOR", "Food Donor");

    private final String dbValue;
    private final String displayName;

    Role(String dbValue, String displayName) {
        this.dbValue = dbValue;
        this.displayName = displayName;
    }

    public String getDbValue() {
        return dbValue;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Maps legacy and new role strings safely, defaulting unknown/missing values to REGULAR_USER.
     */
    public static Role fromString(String value) {
        if (value == null || value.isBlank()) {
            return REGULAR_USER;
        }
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        return switch (normalized) {
            case "ADMIN", "ADMINISTRATOR" -> ADMIN;
            case "FOOD_DONOR", "DONOR" -> FOOD_DONOR;
            case "USER", "REGULAR_USER", "NORMAL_USER" -> REGULAR_USER;
            default -> REGULAR_USER;
        };
    }

    public static List<Role> publicRegistrationRoles() {
        return List.of(REGULAR_USER, FOOD_DONOR);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
