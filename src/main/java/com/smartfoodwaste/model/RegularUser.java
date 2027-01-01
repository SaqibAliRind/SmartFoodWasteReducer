package com.smartfoodwaste.model;

import java.time.Instant;
import java.util.List;

/**
 * Regular user focused on personal food inventory, expiry alerts, recipes, and shopping list.
 */
public class RegularUser extends User {

    public RegularUser(String id, String fullName, String username, String email, String phone,
                       String password, AccountStatus accountStatus, Instant createdAt, Instant updatedAt) {
        super(id, fullName, username, email, phone, password, Role.REGULAR_USER, accountStatus, createdAt, updatedAt);
    }

    @Override
    public String getDashboardView() {
        return "/fxml/dashboard-home.fxml";
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }

    @Override
    public List<String> getRolePermissions() {
        return List.of(
                "USER_DASHBOARD", "MANAGE_OWN_INVENTORY", "VIEW_EXPIRY_ALERTS",
                "TRACK_WASTE", "RECIPE_SUGGESTIONS", "SHOPPING_LIST",
                "BROWSE_DONATIONS", "PERSONAL_ANALYTICS", "MANAGE_PROFILE"
        );
    }
}
