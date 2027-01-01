package com.smartfoodwaste.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Food inventory entity with ownership, storage, pricing, and expiry metadata.
 */
public class FoodItem {

    private String mongoId;
    private String id; // Human-readable foodId e.g. FOOD-0001
    private String name;
    private String category;
    private int quantity;
    private int reservedQuantity;
    private String unit;
    private LocalDate purchaseDate;
    private String expiryDate;
    private String storageLocation;
    private FoodCondition foodCondition;
    private BigDecimal purchasePrice;
    private String notes;
    private String ownerUsername;
    private Instant createdAt;
    private Instant updatedAt;
    private String status;
    private String icon;

    public FoodItem(String id, String name, String category,
                    int quantity, String expiryDate, String status) {
        this(id, name, category, quantity, expiryDate, status, null);
    }

    public FoodItem(String id, String name, String category,
                    int quantity, String expiryDate, String status, String icon) {
        this(null, id, name, category, quantity, "Pieces", LocalDate.now(),
                expiryDate, "Pantry", FoodCondition.GOOD, BigDecimal.ZERO, "",
                null, Instant.now(), Instant.now(), status, icon);
    }

    public FoodItem(String mongoId, String foodId, String name, String category,
                    int quantity, String unit, LocalDate purchaseDate, String expiryDate,
                    String storageLocation, FoodCondition foodCondition, BigDecimal purchasePrice,
                    String notes, String ownerUsername, Instant createdAt, Instant updatedAt,
                    String status, String icon) {
        this.mongoId = mongoId;
        this.id = foodId;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.unit = (unit != null && !unit.isBlank()) ? unit : "Pieces";
        this.purchaseDate = purchaseDate != null ? purchaseDate : LocalDate.now();
        this.expiryDate = expiryDate;
        this.storageLocation = (storageLocation != null && !storageLocation.isBlank()) ? storageLocation : "Pantry";
        this.foodCondition = foodCondition != null ? foodCondition : FoodCondition.GOOD;
        this.purchasePrice = purchasePrice != null ? purchasePrice : BigDecimal.ZERO;
        this.notes = notes != null ? notes : "";
        this.ownerUsername = ownerUsername;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : Instant.now();
        this.status = (status != null && !status.isBlank()) ? status : "Available";
        this.icon = icon;
    }

    public String getMongoId() { return mongoId; }
    public void setMongoId(String mongoId) { this.mongoId = mongoId; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFoodId() { return id; }
    public void setFoodId(String foodId) { this.id = foodId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getReservedQuantity() { return Math.max(0, reservedQuantity); }
    public void setReservedQuantity(int reservedQuantity) { this.reservedQuantity = Math.max(0, reservedQuantity); }

    public int getUnreservedQuantity() { return Math.max(0, quantity - Math.max(0, reservedQuantity)); }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = (unit != null && !unit.isBlank()) ? unit : "Pieces"; }

    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }

    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public LocalDate getExpiryLocalDate() {
        try {
            return expiryDate != null ? LocalDate.parse(expiryDate) : null;
        } catch (Exception ex) {
            return null;
        }
    }

    public String getStorageLocation() { return storageLocation; }
    public void setStorageLocation(String storageLocation) {
        this.storageLocation = (storageLocation != null && !storageLocation.isBlank()) ? storageLocation : "Pantry";
    }

    public FoodCondition getFoodCondition() { return foodCondition; }
    public void setFoodCondition(FoodCondition foodCondition) {
        this.foodCondition = foodCondition != null ? foodCondition : FoodCondition.GOOD;
    }

    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice != null ? purchasePrice : BigDecimal.ZERO;
    }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes != null ? notes : ""; }

    public String getOwnerUsername() { return ownerUsername; }
    public void setOwnerUsername(String ownerUsername) { this.ownerUsername = ownerUsername; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
}
