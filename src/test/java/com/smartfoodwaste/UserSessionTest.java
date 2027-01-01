package com.smartfoodwaste;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.UserFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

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
        assertFalse(UserSession.isRegularUser());
        assertFalse(UserSession.isFoodDonor());
        assertNull(UserSession.getCurrentUser());
    }

    @Test
    void adminRoleChecksWork() {
        UserSession.setCurrentUser(new User("admin1", "admin@example.com", "", "Admin"));
        assertTrue(UserSession.isLoggedIn());
        assertTrue(UserSession.isAdmin());
        assertFalse(UserSession.isRegularUser());
        assertFalse(UserSession.isFoodDonor());
    }

    @Test
    void regularUserRoleChecksWork() {
        UserSession.setCurrentUser(new User("user1", "user@example.com", "", "User"));
        assertTrue(UserSession.isLoggedIn());
        assertFalse(UserSession.isAdmin());
        assertTrue(UserSession.isRegularUser());
        assertTrue(UserSession.isNormalUser());
        assertFalse(UserSession.isFoodDonor());
    }

    @Test
    void foodDonorRoleChecksWork() {
        User donor = UserFactory.create("1", "Ali Donor", "donor1", "donor@example.com", "03001234567",
                "", Role.FOOD_DONOR, AccountStatus.ACTIVE, Instant.now(), Instant.now());
        UserSession.setCurrentUser(donor);
        assertTrue(UserSession.isLoggedIn());
        assertTrue(UserSession.isFoodDonor());
        assertFalse(UserSession.isAdmin());
        assertFalse(UserSession.isRegularUser());
    }

    @Test
    void logoutClearsSession() {
        UserSession.setCurrentUser(new User("admin1", "admin@example.com", "", "Admin"));
        UserSession.logout();
        assertFalse(UserSession.isLoggedIn());
        assertFalse(UserSession.isAdmin());
        assertNull(UserSession.getCurrentRole());
    }
}
