package com.smartfoodwaste.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Model representing a food donation listing and its request/completion lifecycle.
 */
public class Donation {

    private String donationId;
    private String foodItemId;
    private String foodName;
    private String donorUsername;
    private String donorName;
    private String donorContact;
    private String requestedBy;
    private String recipientName;
    private int donationQuantity;
    private int availableQuantity;
    private String unit;
    private String pickupLocation;
    private String notes;
    private DonationStatus status;
    private String legacyStatus;
    private String donationDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;

    public Donation() {
        this.status = DonationStatus.AVAILABLE;
        this.unit = "Pieces";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        this.donationDate = LocalDate.now().toString();
    }

    /**
     * Legacy constructor preserved for backward compatibility.
     */
    public Donation(String donationId, String foodName, String donorName, String donorContact,
                    int quantity, String donationDate, String status) {
        this();
        this.donationId = donationId;
        this.foodName = foodName;
        this.donorName = donorName;
        this.donorContact = donorContact;
        this.donationQuantity = Math.max(0, quantity);
        this.availableQuantity = this.donationQuantity;
        this.donationDate = donationDate == null ? LocalDate.now().toString() : donationDate;
        setStatus(status);
    }

    public String getDonationId() { return donationId; }
    public void setDonationId(String donationId) { this.donationId = donationId; }

    public String getFoodItemId() { return foodItemId; }
    public void setFoodItemId(String foodItemId) { this.foodItemId = foodItemId; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getDonorUsername() { return donorUsername; }
    public void setDonorUsername(String donorUsername) { this.donorUsername = donorUsername; }

    public String getDonorName() { return donorName; }
    public void setDonorName(String donorName) { this.donorName = donorName; }

    public String getDonorContact() { return donorContact; }
    public void setDonorContact(String donorContact) { this.donorContact = donorContact; }

    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public int getDonationQuantity() { return donationQuantity; }
    public void setDonationQuantity(int donationQuantity) {
        if (donationQuantity < 0) {
            throw new IllegalArgumentException("Donation quantity cannot be negative.");
        }
        this.donationQuantity = donationQuantity;
    }

    /** Convenience alias for legacy table bindings. */
    public int getQuantity() { return donationQuantity; }
    public void setQuantity(int quantity) { setDonationQuantity(quantity); }

    public int getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(int availableQuantity) {
        this.availableQuantity = Math.max(0, availableQuantity);
    }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = (unit == null || unit.isBlank()) ? "Pieces" : unit.trim(); }

    public String getPickupLocation() { return pickupLocation; }
    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation == null ? "" : pickupLocation.trim();
    }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes.trim(); }

    public DonationStatus getDonationStatus() { return status == null ? DonationStatus.AVAILABLE : status; }
    public void setDonationStatus(DonationStatus status) {
        this.status = status == null ? DonationStatus.AVAILABLE : status;
        this.legacyStatus = null;
    }

    /** String representation for JavaFX table columns & legacy callers. */
    public String getStatus() {
        return legacyStatus != null ? legacyStatus : getDonationStatus().getDisplayName();
    }
    public void setStatus(String status) {
        this.status = DonationStatus.fromString(status);
        this.legacyStatus = "Pending".equalsIgnoreCase(status != null ? status.trim() : "") ? "Pending" : null;
    }

    public String getDonationDate() { return donationDate; }
    public void setDonationDate(String donationDate) { this.donationDate = donationDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
