package com.smartfoodwaste.model;

/**
 * Four-tier food expiry classification.
 */
public enum ExpiryStatus {
    FRESH("Fresh"),
    EXPIRING_SOON("Expiring Soon"),
    URGENT("Urgent"),
    EXPIRED("Expired");

    private final String displayName;

    ExpiryStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
