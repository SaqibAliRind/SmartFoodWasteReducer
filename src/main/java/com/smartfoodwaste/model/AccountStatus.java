package com.smartfoodwaste.model;

/**
 * Account lifecycle statuses for registered users.
 */
public enum AccountStatus {
    ACTIVE("ACTIVE", "Active"),
    INACTIVE("INACTIVE", "Inactive"),
    SUSPENDED("SUSPENDED", "Suspended");

    private final String dbValue;
    private final String displayName;

    AccountStatus(String dbValue, String displayName) {
        this.dbValue = dbValue;
        this.displayName = displayName;
    }

    public String getDbValue() {
        return dbValue;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static AccountStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return ACTIVE;
        }
        return switch (value.trim().toUpperCase()) {
            case "INACTIVE" -> INACTIVE;
            case "SUSPENDED" -> SUSPENDED;
            default -> ACTIVE;
        };
    }

    @Override
    public String toString() {
        return displayName;
    }
}
