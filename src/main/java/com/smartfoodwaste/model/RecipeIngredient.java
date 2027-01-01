package com.smartfoodwaste.model;

/**
 * Represents a required ingredient and quantity for a Recipe.
 */
public class RecipeIngredient {

    private String ingredientName;
    private double requiredQuantity;
    private String unit;

    public RecipeIngredient() {
        this.requiredQuantity = 1.0;
        this.unit = "Pieces";
    }

    public RecipeIngredient(String ingredientName, double requiredQuantity, String unit) {
        this.ingredientName = ingredientName != null ? ingredientName.trim() : "";
        this.requiredQuantity = Math.max(0.1, requiredQuantity);
        this.unit = (unit != null && !unit.isBlank()) ? unit.trim() : "Pieces";
    }

    public String getIngredientName() { return ingredientName; }
    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName != null ? ingredientName.trim() : "";
    }

    public double getRequiredQuantity() { return requiredQuantity; }
    public void setRequiredQuantity(double requiredQuantity) {
        this.requiredQuantity = Math.max(0.1, requiredQuantity);
    }

    public String getUnit() { return unit; }
    public void setUnit(String unit) {
        this.unit = (unit != null && !unit.isBlank()) ? unit.trim() : "Pieces";
    }

    @Override
    public String toString() {
        String qtyStr = (requiredQuantity == Math.floor(requiredQuantity))
                ? String.valueOf((int) requiredQuantity)
                : String.valueOf(requiredQuantity);
        return ingredientName + " (" + qtyStr + " " + unit + ")";
    }
}
