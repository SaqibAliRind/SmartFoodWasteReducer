package com.smartfoodwaste.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Model representing a recorded food waste event with proportional financial loss.
 */
public class WasteRecord {

    private String wasteId;
    private String foodItemId;
    private String foodName;
    private String ownerUsername;
    private int wastedQuantity;
    private String unit;
    private WasteReason wasteReason;
    private BigDecimal purchasePrice;
    private BigDecimal estimatedLoss;
    private String notes;
    private LocalDateTime recordedAt;

    public WasteRecord() {
        this.wasteReason = WasteReason.OTHER;
        this.purchasePrice = BigDecimal.ZERO;
        this.estimatedLoss = BigDecimal.ZERO;
        this.recordedAt = LocalDateTime.now();
        this.unit = "Pieces";
    }

    public WasteRecord(String wasteId, String foodItemId, String foodName, String ownerUsername,
                       int wastedQuantity, String unit, WasteReason wasteReason,
                       BigDecimal purchasePrice, BigDecimal estimatedLoss, String notes,
                       LocalDateTime recordedAt) {
        this.wasteId = wasteId;
        this.foodItemId = foodItemId;
        this.foodName = foodName;
        this.ownerUsername = ownerUsername;
        setWastedQuantity(wastedQuantity);
        this.unit = (unit == null || unit.isBlank()) ? "Pieces" : unit.trim();
        this.wasteReason = wasteReason == null ? WasteReason.OTHER : wasteReason;
        this.purchasePrice = purchasePrice == null ? BigDecimal.ZERO : purchasePrice.max(BigDecimal.ZERO);
        this.estimatedLoss = estimatedLoss == null
                ? calculateEstimatedLoss(this.purchasePrice, this.wastedQuantity)
                : estimatedLoss.max(BigDecimal.ZERO);
        this.notes = notes == null ? "" : notes.trim();
        this.recordedAt = recordedAt == null ? LocalDateTime.now() : recordedAt;
    }

    /**
     * Calculates estimated financial loss as Purchase Price Per Unit * Wasted Quantity.
     */
    public static BigDecimal calculateEstimatedLoss(BigDecimal pricePerUnit, int wastedQuantity) {
        if (pricePerUnit == null || pricePerUnit.compareTo(BigDecimal.ZERO) <= 0 || wastedQuantity <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return pricePerUnit.multiply(BigDecimal.valueOf(wastedQuantity)).setScale(2, RoundingMode.HALF_UP);
    }

    public String getWasteId() { return wasteId; }
    public void setWasteId(String wasteId) { this.wasteId = wasteId; }

    public String getFoodItemId() { return foodItemId; }
    public void setFoodItemId(String foodItemId) { this.foodItemId = foodItemId; }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getOwnerUsername() { return ownerUsername; }
    public void setOwnerUsername(String ownerUsername) { this.ownerUsername = ownerUsername; }

    public int getWastedQuantity() { return wastedQuantity; }
    public void setWastedQuantity(int wastedQuantity) {
        if (wastedQuantity <= 0) {
            throw new IllegalArgumentException("Wasted quantity must be greater than zero.");
        }
        this.wastedQuantity = wastedQuantity;
    }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = (unit == null || unit.isBlank()) ? "Pieces" : unit.trim(); }

    public WasteReason getWasteReason() { return wasteReason; }
    public void setWasteReason(WasteReason wasteReason) {
        this.wasteReason = wasteReason == null ? WasteReason.OTHER : wasteReason;
    }

    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice == null ? BigDecimal.ZERO : purchasePrice.max(BigDecimal.ZERO);
    }

    public BigDecimal getEstimatedLoss() { return estimatedLoss; }
    public void setEstimatedLoss(BigDecimal estimatedLoss) {
        this.estimatedLoss = estimatedLoss == null ? BigDecimal.ZERO : estimatedLoss.max(BigDecimal.ZERO);
    }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes.trim(); }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt == null ? LocalDateTime.now() : recordedAt;
    }
}
