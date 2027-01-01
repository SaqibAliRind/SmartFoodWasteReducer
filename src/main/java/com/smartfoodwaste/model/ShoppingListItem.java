package com.smartfoodwaste.model;

import java.time.Instant;

/**
 * Individual item inside a user's ShoppingList.
 */
public class ShoppingListItem {

    private String itemId;
    private String ingredientName;
    private double quantity;
    private String unit;
    private boolean purchased;
    private String sourceRecipeId;
    private Instant addedAt;
    private Instant updatedAt;

    public ShoppingListItem() {
        this.quantity = 1.0;
        this.unit = "Pieces";
        this.purchased = false;
        this.addedAt = Instant.now();
        this.updatedAt = this.addedAt;
    }

    public ShoppingListItem(String itemId, String ingredientName, double quantity, String unit,
                            boolean purchased, String sourceRecipeId, Instant addedAt, Instant updatedAt) {
        this.itemId = itemId;
        this.ingredientName = ingredientName != null ? ingredientName.trim() : "";
        setQuantity(quantity);
        this.unit = (unit != null && !unit.isBlank()) ? unit.trim() : "Pieces";
        this.purchased = purchased;
        this.sourceRecipeId = sourceRecipeId;
        this.addedAt = addedAt != null ? addedAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.addedAt;
    }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getIngredientName() { return ingredientName; }
    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName != null ? ingredientName.trim() : "";
    }

    public double getQuantity() { return quantity; }
    public void setQuantity(double quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        this.quantity = quantity;
    }

    public String getUnit() { return unit; }
    public void setUnit(String unit) {
        this.unit = (unit != null && !unit.isBlank()) ? unit.trim() : "Pieces";
    }

    public boolean isPurchased() { return purchased; }
    public void setPurchased(boolean purchased) { this.purchased = purchased; }

    public String getSourceRecipeId() { return sourceRecipeId; }
    public void setSourceRecipeId(String sourceRecipeId) { this.sourceRecipeId = sourceRecipeId; }

    public Instant getAddedAt() { return addedAt; }
    public void setAddedAt(Instant addedAt) { this.addedAt = addedAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
