package com.smartfoodwaste;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserSessionTest {

    @AfterEach
    void cleanup() {
        UserSession.logout();
    }

    @Test
    void loggedOutByDefault() {
        UserSession.logout();
        assertFalse(UserSession.isLoggedIn());
        assertFalse(UserSession.isAdmin());
        assertFalse(UserSession.isNormalUser());
        assertNull(UserSession.getCurrentUser());
    }

    @Test
    void adminRoleChecksWork() {
        UserSession.setCurrentUser(new User("admin1", "admin@example.com", "", "Admin"));
        assertTrue(UserSession.isLoggedIn());
        assertTrue(UserSession.isAdmin());
        assertFalse(UserSession.isNormalUser());
    }

    @Test
    void normalUserRoleChecksWork() {
        UserSession.setCurrentUser(new User("user1", "user@example.com", "", "User"));
        assertTrue(UserSession.isLoggedIn());
        assertFalse(UserSession.isAdmin());
        assertTrue(UserSession.isNormalUser());
    }

    @Test
    void logoutClearsSession() {
        UserSession.setCurrentUser(new User("admin1", "admin@example.com", "", "Admin"));
        UserSession.logout();
        assertFalse(UserSession.isLoggedIn());
        assertFalse(UserSession.isAdmin());
    }
}
