package com.smartfoodwaste.model;

import java.time.Instant;
import java.util.List;

/**
 * Administrator user with full system, user management, and reporting privileges.
 */
public class AdminUser extends User {

    public AdminUser(String id, String fullName, String username, String email, String phone,
                     String password, AccountStatus accountStatus, Instant createdAt, Instant updatedAt) {
        super(id, fullName, username, email, phone, password, Role.ADMIN, accountStatus, createdAt, updatedAt);
    }

    @Override
    public String getDashboardView() {
        return "/fxml/dashboard-admin.fxml";
    }

    @Override
    public boolean canManageUsers() {
        return true;
    }

    @Override
    public List<String> getRolePermissions() {
        return List.of(
                "ADMIN_DASHBOARD", "MANAGE_USERS", "MANAGE_ALL_INVENTORY",
                "VIEW_EXPIRY_ALERTS", "MANAGE_ALL_DONATIONS", "MANAGE_WASTE",
                "MANAGE_RECIPES", "GLOBAL_ANALYTICS", "PDF_REPORTS", "SYSTEM_SETTINGS"
        );
    }
}
