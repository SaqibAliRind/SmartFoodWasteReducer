package com.smartfoodwaste.model;

import java.time.Instant;

/**
 * Persistent per-user application settings stored in UserSettings collection.
 */
public class AppSettings {

    private String ownerUsername;
    private boolean darkTheme;
    private boolean notificationsEnabled;
    private boolean expiryNotifications;
    private boolean donationNotifications;
    private boolean recipeNotifications;
    private boolean shoppingNotifications;
    private String dateFormat;
    private String timeFormat;
    private String preferredUnit;
    private boolean autoRefreshDashboard;
    private Instant updatedAt;

    public AppSettings() {
        this.darkTheme = false;
        this.notificationsEnabled = true;
        this.expiryNotifications = true;
        this.donationNotifications = true;
        this.recipeNotifications = true;
        this.shoppingNotifications = true;
        this.dateFormat = "yyyy-MM-dd";
        this.timeFormat = "hh:mm:ss a";
        this.preferredUnit = "kg";
        this.autoRefreshDashboard = true;
        this.updatedAt = Instant.now();
    }

    public static AppSettings defaultsFor(String username) {
        AppSettings s = new AppSettings();
        s.setOwnerUsername(username);
        return s;
    }

    public String getOwnerUsername() { return ownerUsername; }
    public void setOwnerUsername(String ownerUsername) { this.ownerUsername = ownerUsername; }

    public boolean isDarkTheme() { return darkTheme; }
    public void setDarkTheme(boolean darkTheme) { this.darkTheme = darkTheme; }

    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }

    public boolean isExpiryNotifications() { return expiryNotifications; }
    public void setExpiryNotifications(boolean expiryNotifications) { this.expiryNotifications = expiryNotifications; }

    public boolean isDonationNotifications() { return donationNotifications; }
    public void setDonationNotifications(boolean donationNotifications) { this.donationNotifications = donationNotifications; }

    public boolean isRecipeNotifications() { return recipeNotifications; }
    public void setRecipeNotifications(boolean recipeNotifications) { this.recipeNotifications = recipeNotifications; }

    public boolean isShoppingNotifications() { return shoppingNotifications; }
    public void setShoppingNotifications(boolean shoppingNotifications) { this.shoppingNotifications = shoppingNotifications; }

    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) {
        this.dateFormat = (dateFormat != null && !dateFormat.isBlank()) ? dateFormat : "yyyy-MM-dd";
    }

    public String getTimeFormat() { return timeFormat; }
    public void setTimeFormat(String timeFormat) {
        this.timeFormat = (timeFormat != null && !timeFormat.isBlank()) ? timeFormat : "hh:mm:ss a";
    }

    public String getPreferredUnit() { return preferredUnit; }
    public void setPreferredUnit(String preferredUnit) {
        this.preferredUnit = (preferredUnit != null && !preferredUnit.isBlank()) ? preferredUnit : "kg";
    }

    public boolean isAutoRefreshDashboard() { return autoRefreshDashboard; }
    public void setAutoRefreshDashboard(boolean autoRefreshDashboard) { this.autoRefreshDashboard = autoRefreshDashboard; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
