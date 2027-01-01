package com.smartfoodwaste.model;

import java.time.Instant;
import java.util.List;

/**
 * Food Donor user focused on listing surplus food, managing donation requests, and donation history.
 */
public class FoodDonor extends User {

    public FoodDonor(String id, String fullName, String username, String email, String phone,
                     String password, AccountStatus accountStatus, Instant createdAt, Instant updatedAt) {
        super(id, fullName, username, email, phone, password, Role.FOOD_DONOR, accountStatus, createdAt, updatedAt);
    }

    @Override
    public String getDashboardView() {
        return "/fxml/dashboard-donor.fxml";
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }

    @Override
    public List<String> getRolePermissions() {
        return List.of(
                "DONOR_DASHBOARD", "LIST_DONATIONS", "MANAGE_OWN_DONATIONS",
                "HANDLE_DONATION_REQUESTS", "VIEW_DONATION_HISTORY",
                "DONATION_ANALYTICS", "MANAGE_PROFILE"
        );
    }
}
