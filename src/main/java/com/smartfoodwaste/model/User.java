package com.smartfoodwaste.model;

import java.time.Instant;
import java.util.List;

/**
 * Base user entity demonstrating Encapsulation, Inheritance, and Polymorphism.
 */
public class User {

    private String id;
    private String fullName;
    private String username;
    private String email;
    private String phone;
    private String password;
    private String role;
    private AccountStatus accountStatus;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean expiryNotificationsEnabled;
    private boolean lowStockNotificationsEnabled;

    // Backward-compatible constructor
    public User(String username, String email, String password, String role) {
        this(null, username, username, email, "", password, Role.fromString(role), AccountStatus.ACTIVE, Instant.now(), Instant.now());
    }

    public User(String id, String fullName, String username, String email, String phone,
                String password, Role role, AccountStatus accountStatus,
                Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.fullName = (fullName != null && !fullName.isBlank()) ? fullName : username;
        this.username = username;
        this.email = email;
        this.phone = phone != null ? phone : "";
        this.password = password;
        this.role = role != null ? role.getDbValue() : Role.REGULAR_USER.getDbValue();
        this.accountStatus = accountStatus != null ? accountStatus : AccountStatus.ACTIVE;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : Instant.now();
        this.expiryNotificationsEnabled = true;
        this.lowStockNotificationsEnabled = true;
    }

    // Polymorphic methods overridden by AdminUser, RegularUser, and FoodDonor
    public String getDashboardView() {
        return "/fxml/dashboard-home.fxml";
    }

    public boolean canManageUsers() {
        return Role.fromString(role) == Role.ADMIN;
    }

    public List<String> getRolePermissions() {
        return List.of("VIEW_DASHBOARD", "MANAGE_PROFILE");
    }

    public Role getRoleEnum() {
        return Role.fromString(role);
    }

    // Getters & Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public void setRoleEnum(Role role) {
        this.role = role != null ? role.getDbValue() : Role.REGULAR_USER.getDbValue();
    }

    public AccountStatus getAccountStatus() { return accountStatus; }
    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus != null ? accountStatus : AccountStatus.ACTIVE;
    }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public boolean isExpiryNotificationsEnabled() { return expiryNotificationsEnabled; }
    public void setExpiryNotificationsEnabled(boolean expiryNotificationsEnabled) {
        this.expiryNotificationsEnabled = expiryNotificationsEnabled;
    }

    public boolean isLowStockNotificationsEnabled() { return lowStockNotificationsEnabled; }
    public void setLowStockNotificationsEnabled(boolean lowStockNotificationsEnabled) {
        this.lowStockNotificationsEnabled = lowStockNotificationsEnabled;
    }
}
