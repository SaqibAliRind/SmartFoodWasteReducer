package com.smartfoodwaste;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.AdminUser;
import com.smartfoodwaste.model.FoodDonor;
import com.smartfoodwaste.model.RegularUser;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.UserFactory;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class Phase3RbacAndHierarchyTest {

    @AfterEach
    void cleanup() {
        UserSession.logout();
    }

    @Test
    void roleEnumMapsLegacyAndNewRolesSafely() {
        assertEquals(Role.ADMIN, Role.fromString("Admin"));
        assertEquals(Role.ADMIN, Role.fromString("ADMIN"));
        assertEquals(Role.REGULAR_USER, Role.fromString("User"));
        assertEquals(Role.REGULAR_USER, Role.fromString("REGULAR_USER"));
        assertEquals(Role.FOOD_DONOR, Role.fromString("FOOD_DONOR"));
        assertEquals(Role.REGULAR_USER, Role.fromString("unknown_role"));
        assertEquals(Role.REGULAR_USER, Role.fromString(null));

        assertFalse(Role.publicRegistrationRoles().contains(Role.ADMIN));
        assertTrue(Role.publicRegistrationRoles().contains(Role.REGULAR_USER));
        assertTrue(Role.publicRegistrationRoles().contains(Role.FOOD_DONOR));
    }

    @Test
    void userSubclassesDemonstrateInheritanceAndPolymorphism() {
        Instant now = Instant.now();
        User admin = UserFactory.create("1", "Admin One", "admin1", "a@test.com", "0300", "", Role.ADMIN, AccountStatus.ACTIVE, now, now);
        User regular = UserFactory.create("2", "User One", "user1", "u@test.com", "0301", "", Role.REGULAR_USER, AccountStatus.ACTIVE, now, now);
        User donor = UserFactory.create("3", "Donor One", "donor1", "d@test.com", "0302", "", Role.FOOD_DONOR, AccountStatus.ACTIVE, now, now);

        assertInstanceOf(AdminUser.class, admin);
        assertInstanceOf(RegularUser.class, regular);
        assertInstanceOf(FoodDonor.class, donor);

        assertTrue(admin.canManageUsers());
        assertFalse(regular.canManageUsers());
        assertFalse(donor.canManageUsers());

        assertEquals("/fxml/dashboard-admin.fxml", admin.getDashboardView());
        assertEquals("/fxml/dashboard-home.fxml", regular.getDashboardView());
        assertEquals("/fxml/dashboard-donor.fxml", donor.getDashboardView());

        assertTrue(admin.getRolePermissions().contains("MANAGE_USERS"));
        assertFalse(regular.getRolePermissions().contains("MANAGE_USERS"));
        assertTrue(donor.getRolePermissions().contains("HANDLE_DONATION_REQUESTS"));
    }

    @Test
    void userFactoryHandlesLegacyMongoDocumentsWithoutNewFields() {
        Document legacyDoc = new Document("username", "saqib")
                .append("email", "saqib@example.com")
                .append("role", "Admin");

        User mapped = UserFactory.fromDocument(legacyDoc);
        assertNotNull(mapped);
        assertInstanceOf(AdminUser.class, mapped);
        assertEquals("saqib", mapped.getFullName());
        assertEquals(AccountStatus.ACTIVE, mapped.getAccountStatus());
        assertTrue(mapped.isExpiryNotificationsEnabled());
    }

    @Test
    void accountStatusEnumHandlesDefaultsAndValues() {
        assertEquals(AccountStatus.ACTIVE, AccountStatus.fromString(null));
        assertEquals(AccountStatus.INACTIVE, AccountStatus.fromString("INACTIVE"));
        assertEquals(AccountStatus.SUSPENDED, AccountStatus.fromString("suspended"));
    }

    @Test
    void nonAdminCannotInvokeUserManagementOperations() {
        User regular = UserFactory.create("2", "User One", "user1", "u@test.com", "0301", "", Role.REGULAR_USER, AccountStatus.ACTIVE, Instant.now(), Instant.now());
        UserSession.setCurrentUser(regular);

        UserManager manager = new UserManager();
        try {
            assertThrows(SecurityException.class, manager::getAllUsers);
            assertThrows(SecurityException.class, () -> manager.updateAccountStatus("someone", AccountStatus.INACTIVE));
            assertThrows(SecurityException.class, () -> manager.deleteUser("someone"));
            assertThrows(SecurityException.class, () -> manager.promoteUserToAdmin("u@test.com"));

            User adminAttempt = UserFactory.create(null, "Hacker", "hack", "h@test.com", "0300", "Password123", Role.ADMIN, AccountStatus.ACTIVE, Instant.now(), Instant.now());
            assertThrows(SecurityException.class, () -> manager.registerUser(adminAttempt));
        } finally {
            manager.closeConnection();
        }
    }
}
