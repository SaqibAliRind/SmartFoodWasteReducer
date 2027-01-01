package com.smartfoodwaste.model;

import org.bson.Document;

import java.time.Instant;

/**
 * Factory converting Role values and MongoDB User documents into the appropriate User subclass.
 */
public final class UserFactory {

    private UserFactory() {
    }

    public static User create(String id, String fullName, String username, String email, String phone,
                              String password, Role role, AccountStatus status,
                              Instant createdAt, Instant updatedAt) {
        Role safeRole = role != null ? role : Role.REGULAR_USER;
        return switch (safeRole) {
            case ADMIN -> new AdminUser(id, fullName, username, email, phone, password, status, createdAt, updatedAt);
            case FOOD_DONOR -> new FoodDonor(id, fullName, username, email, phone, password, status, createdAt, updatedAt);
            case REGULAR_USER -> new RegularUser(id, fullName, username, email, phone, password, status, createdAt, updatedAt);
        };
    }

    /**
     * Safely maps legacy and extended MongoDB Users documents into AdminUser, RegularUser, or FoodDonor.
     */
    public static User fromDocument(Document doc) {
        if (doc == null) {
            return null;
        }
        String id = doc.getObjectId("_id") != null ? doc.getObjectId("_id").toHexString() : "";
        String username = doc.getString("username");
        String fullName = doc.getString("fullName");
        if (fullName == null || fullName.isBlank()) {
            fullName = username;
        }
        String email = doc.getString("email");
        String phone = doc.getString("phone");
        Role role = Role.fromString(doc.getString("role"));
        AccountStatus status = AccountStatus.fromString(doc.getString("accountStatus"));

        Instant createdAt = parseInstant(doc.getString("createdAt"));
        Instant updatedAt = parseInstant(doc.getString("updatedAt"));

        User user = create(id, fullName, username, email, phone, "", role, status, createdAt, updatedAt);

        Boolean expNotif = doc.getBoolean("expiryNotificationsEnabled");
        if (expNotif != null) {
            user.setExpiryNotificationsEnabled(expNotif);
        }
        Boolean lowNotif = doc.getBoolean("lowStockNotificationsEnabled");
        if (lowNotif != null) {
            user.setLowStockNotificationsEnabled(lowNotif);
        }
        return user;
    }

    private static Instant parseInstant(String iso) {
        if (iso == null || iso.isBlank()) {
            return Instant.now();
        }
        try {
            return Instant.parse(iso);
        } catch (Exception ex) {
            return Instant.now();
        }
    }
}
