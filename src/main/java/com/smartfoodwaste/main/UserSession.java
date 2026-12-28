
package com.smartfoodwaste.main;

import com.smartfoodwaste.model.User;

public class UserSession {

    private static User currentUser;

    // Set Logged-in User
    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    // Get Logged-in User
    public static User getCurrentUser() {
        return currentUser;
    }

    // Check Login Status
    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    // Check Admin Role
    public static boolean isAdmin() {

        if (currentUser == null) {
            return false;
        }

        return "Admin".equalsIgnoreCase(
                currentUser.getRole()
        );
    }

    // Check Normal User Role
    public static boolean isNormalUser() {

        if (currentUser == null) {
            return false;
        }

        return "User".equalsIgnoreCase(
                currentUser.getRole()
        );
    }

    // Logout User
    public static void logout() {
        currentUser = null;
    }
}
