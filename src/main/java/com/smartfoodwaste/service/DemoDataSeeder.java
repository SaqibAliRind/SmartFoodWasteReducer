package com.smartfoodwaste.service;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.FoodItem;

import java.time.LocalDate;
import java.util.List;

/**
 * Optional Admin-only helper to populate realistic sample food and donation records
 * for testing or demonstrations without overwriting existing IDs.
 */
public final class DemoDataSeeder {

    private DemoDataSeeder() {
    }

    public static int seedSampleData() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Only Admin users can seed demo data.");
        }

        LocalDate today = LocalDate.now();
        List<FoodItem> sampleFoods = List.of(
                new FoodItem("F101", "Rice", "Grains", 20, today.plusDays(30).toString(), "Available"),
                new FoodItem("F102", "Bread", "Bakery", 4, today.plusDays(2).toString(), "Available"),
                new FoodItem("F103", "Tomato", "Vegetables", 12, today.plusDays(4).toString(), "Available"),
                new FoodItem("F104", "Chicken", "Meat", 15, today.plusDays(6).toString(), "Used"),
                new FoodItem("F105", "Egg", "Dairy", 18, today.plusDays(10).toString(), "Used"),
                new FoodItem("F106", "Potato", "Vegetables", 3, today.minusDays(1).toString(), "Wasted")
        );

        List<Donation> sampleDonations = List.of(
                new Donation("D101", "Rice", "Green Kitchen", "0300-5551122", 10, today.toString(), "Completed"),
                new Donation("D102", "Bread", "City Bakery", "0301-8884433", 6, today.toString(), "Pending")
        );

        int inserted = 0;
        FoodManager foodManager = new FoodManager();
        try {
            for (FoodItem item : sampleFoods) {
                try {
                    foodManager.addFood(item);
                    inserted++;
                } catch (IllegalArgumentException ignored) {
                    // Skip if ID already exists
                }
            }
        } finally {
            foodManager.closeConnection();
        }

        DonationManager donationManager = new DonationManager();
        try {
            for (Donation donation : sampleDonations) {
                try {
                    donationManager.addDonation(donation);
                    inserted++;
                } catch (IllegalArgumentException ignored) {
                    // Skip if ID already exists
                }
            }
        } finally {
            donationManager.closeConnection();
        }

        return inserted;
    }
}
