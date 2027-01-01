package com.smartfoodwaste.model;

/**
 * Lifecycle status for food donations.
 */
public enum DonationStatus {
    AVAILABLE("Available"),
    REQUESTED("Requested"),
    ACCEPTED("Accepted"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    REJECTED("Rejected");

    private final String displayName;

    DonationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Validates whether transitioning from this status to the target status is permitted.
     */
    public boolean canTransitionTo(DonationStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case AVAILABLE -> target == REQUESTED || target == CANCELLED;
            case REQUESTED -> target == ACCEPTED || target == REJECTED || target == CANCELLED;
            case ACCEPTED -> target == COMPLETED || target == CANCELLED;
            case COMPLETED, CANCELLED, REJECTED -> false;
        };
    }

    public boolean isActiveReservation() {
        return this == AVAILABLE || this == REQUESTED || this == ACCEPTED;
    }

    public static DonationStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return AVAILABLE;
        }
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        if ("PENDING".equals(normalized)) {
            return AVAILABLE;
        }
        for (DonationStatus status : values()) {
            if (status.name().equals(normalized) || status.displayName.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        return AVAILABLE;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
