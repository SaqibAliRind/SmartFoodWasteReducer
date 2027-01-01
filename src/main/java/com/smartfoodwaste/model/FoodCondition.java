package com.smartfoodwaste.model;

/**
 * Condition states for stored food items.
 */
public enum FoodCondition {
    FRESH("Fresh"),
    GOOD("Good"),
    NEAR_EXPIRY("Near Expiry"),
    DAMAGED("Damaged");

    private final String displayName;

    FoodCondition(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static FoodCondition fromString(String value) {
        if (value == null || value.isBlank()) {
            return GOOD;
        }
        String norm = value.trim().toUpperCase().replace(" ", "_");
        return switch (norm) {
            case "FRESH" -> FRESH;
            case "NEAR_EXPIRY" -> NEAR_EXPIRY;
            case "DAMAGED" -> DAMAGED;
            default -> GOOD;
        };
    }

    @Override
    public String toString() {
        return displayName;
    }
}
