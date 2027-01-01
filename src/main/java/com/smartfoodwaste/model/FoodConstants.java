package com.smartfoodwaste.model;

import java.util.List;

/**
 * Predefined lists for Food Categories, Units, Storage Locations, and Conditions.
 */
public final class FoodConstants {

    private FoodConstants() {
    }

    public static final List<String> CATEGORIES = List.of(
            "Fruits", "Vegetables", "Dairy", "Meat", "Seafood",
            "Bakery", "Grains", "Beverages", "Frozen Food", "Snacks", "Other"
    );

    public static final List<String> UNITS = List.of(
            "Kilograms (kg)", "Grams (g)", "Litres (L)", "Millilitres (ml)",
            "Pieces", "Packets", "Bottles", "Boxes", "Dozen"
    );

    public static final List<String> STORAGE_LOCATIONS = List.of(
            "Refrigerator", "Freezer", "Pantry", "Kitchen Shelf", "Storage Room", "Other"
    );

    public static final List<String> STATUSES = List.of(
            "Available", "Used", "Wasted"
    );
}
