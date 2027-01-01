package com.smartfoodwaste.main;

import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;

public class UserSession {

    private static User currentUser;

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static Role getCurrentRole() {
        return currentUser != null ? currentUser.getRoleEnum() : null;
    }

    public static boolean isAdmin() {
        return currentUser != null && currentUser.getRoleEnum() == Role.ADMIN;
    }

    public static boolean isRegularUser() {
        return currentUser != null && currentUser.getRoleEnum() == Role.REGULAR_USER;
    }

    public static boolean isFoodDonor() {
        return currentUser != null && currentUser.getRoleEnum() == Role.FOOD_DONOR;
    }

    /**
     * Backward-compatible alias for isRegularUser().
     */
    public static boolean isNormalUser() {
        return isRegularUser();
    }

    public static void logout() {
        currentUser = null;
    }
}
