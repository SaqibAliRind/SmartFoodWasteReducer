package com.smartfoodwaste;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodCondition;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.UserFactory;
import com.smartfoodwaste.service.ExpiryChecker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Phase4InventoryAndExpiryTest {

    @AfterEach
    void cleanup() {
        UserSession.logout();
    }

    @Test
    void expiryCheckerCalculatesFourTiersAccurately() {
        LocalDate today = LocalDate.of(2027, 1, 10);

        assertEquals(ExpiryStatus.FRESH, ExpiryChecker.getExpiryStatus(today.plusDays(8), today));
        assertEquals("Fresh", ExpiryChecker.getExpiryLabel(today.plusDays(10), today));

        assertEquals(ExpiryStatus.EXPIRING_SOON, ExpiryChecker.getExpiryStatus(today.plusDays(7), today));
        assertEquals(ExpiryStatus.EXPIRING_SOON, ExpiryChecker.getExpiryStatus(today.plusDays(3), today));
        assertEquals("Expiring Soon", ExpiryChecker.getExpiryLabel(today.plusDays(5), today));

        assertEquals(ExpiryStatus.URGENT, ExpiryChecker.getExpiryStatus(today.plusDays(2), today));
        assertEquals(ExpiryStatus.URGENT, ExpiryChecker.getExpiryStatus(today.plusDays(1), today));
        assertEquals("Urgent", ExpiryChecker.getExpiryLabel(today.plusDays(1), today));

        assertEquals(ExpiryStatus.URGENT, ExpiryChecker.getExpiryStatus(today, today));
        assertEquals("Expires Today", ExpiryChecker.getExpiryLabel(today, today));

        assertEquals(ExpiryStatus.EXPIRED, ExpiryChecker.getExpiryStatus(today.minusDays(1), today));
        assertEquals("Expired", ExpiryChecker.getExpiryLabel(today.minusDays(3), today));
    }

    @Test
    void foodItemValidationRejectsInvalidInputs() {
        LocalDate today = LocalDate.now();
        FoodItem emptyName = new FoodItem("FOOD-1", "", "Fruits", 2, today.plusDays(5).toString(), "Available");
        assertThrows(IllegalArgumentException.class, () -> FoodManager.validateFood(emptyName));

        FoodItem zeroQty = new FoodItem("FOOD-2", "Apple", "Fruits", 0, today.plusDays(5).toString(), "Available");
        assertThrows(IllegalArgumentException.class, () -> FoodManager.validateFood(zeroQty));

        FoodItem negPrice = new FoodItem(null, "FOOD-3", "Apple", "Fruits", 2, "Pieces",
                today, today.plusDays(5).toString(), "Pantry", FoodCondition.FRESH,
                new BigDecimal("-5.00"), "", "u1", Instant.now(), Instant.now(), "Available", null);
        assertThrows(IllegalArgumentException.class, () -> FoodManager.validateFood(negPrice));

        FoodItem badDates = new FoodItem(null, "FOOD-4", "Apple", "Fruits", 2, "Pieces",
                today.plusDays(10), today.plusDays(5).toString(), "Pantry", FoodCondition.FRESH,
                BigDecimal.TEN, "", "u1", Instant.now(), Instant.now(), "Available", null);
        assertThrows(IllegalArgumentException.class, () -> FoodManager.validateFood(badDates));
    }

    @Test
    void foodDonorCannotAccessInventoryOperations() {
        User donor = UserFactory.create("d1", "Donor", "donor_test", "d@test.com", "0300",
                "", Role.FOOD_DONOR, AccountStatus.ACTIVE, Instant.now(), Instant.now());
        UserSession.setCurrentUser(donor);

        FoodManager manager = new FoodManager();
        try {
            FoodItem item = new FoodItem(null, "Test", "Fruits", 5, LocalDate.now().plusDays(5).toString(), "Available");
            assertThrows(SecurityException.class, manager::getAllFood);
            assertThrows(SecurityException.class, () -> manager.addFood(item));
            assertThrows(SecurityException.class, () -> manager.updateFood("FOOD-0001", 10));
            assertThrows(SecurityException.class, () -> manager.deleteFood("FOOD-0001"));
        } finally {
            manager.closeConnection();
        }
    }

    @Test
    void regularUserCannotSeeLegacyUnassignedOrModifyOthersFood() {
        User regular = UserFactory.create("u1", "User One", "isolated_test_user_999", "u@test.com", "0300",
                "", Role.REGULAR_USER, AccountStatus.ACTIVE, Instant.now(), Instant.now());
        UserSession.setCurrentUser(regular);

        FoodManager manager = new FoodManager();
        try {
            List<FoodItem> myItems = manager.getAllFood();
            // Legacy items without ownerUsername or items owned by others must not appear
            assertTrue(myItems.stream().allMatch(i -> "isolated_test_user_999".equals(i.getOwnerUsername())));

            // Attempting to update/delete another user's or legacy item must be rejected
            assertThrows(SecurityException.class, () -> manager.updateFood("F001", 99));
            assertThrows(SecurityException.class, () -> manager.deleteFood("F001"));
        } finally {
            manager.closeConnection();
        }
    }

    @Test
    void adminCanAccessGlobalInventoryAndGenerateUniqueIds() {
        User admin = UserFactory.create("a1", "Admin", "admin_test", "a@test.com", "0300",
                "", Role.ADMIN, AccountStatus.ACTIVE, Instant.now(), Instant.now());
        UserSession.setCurrentUser(admin);

        FoodManager manager = new FoodManager();
        try {
            List<FoodItem> all = manager.getAllFood();
            assertNotNull(all);

            String id1 = manager.generateNextFoodId();
            String id2 = manager.generateNextFoodId();
            assertTrue(id1.startsWith("FOOD-"));
            assertTrue(id2.startsWith("FOOD-"));
            assertNotEquals(id1, id2);
        } finally {
            manager.closeConnection();
        }
    }
}
