package com.smartfoodwaste.model;

/**
 * Standardized reasons for recording food waste.
 */
public enum WasteReason {
    EXPIRED("Expired"),
    SPOILED("Spoiled"),
    DAMAGED("Damaged"),
    OVERCOOKED("Overcooked"),
    LEFTOVER("Leftover"),
    CONTAMINATED("Contaminated"),
    OTHER("Other");

    private final String displayName;

    WasteReason(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static WasteReason fromString(String value) {
        if (value == null || value.isBlank()) {
            return OTHER;
        }
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        for (WasteReason reason : values()) {
            if (reason.name().equals(normalized) || reason.displayName.equalsIgnoreCase(value.trim())) {
                return reason;
            }
        }
        return OTHER;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
