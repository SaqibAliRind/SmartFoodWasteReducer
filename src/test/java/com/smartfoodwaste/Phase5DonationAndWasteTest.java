package com.smartfoodwaste;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.manager.WasteManager;
import com.smartfoodwaste.model.*;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Phase5DonationAndWasteTest {

    private static final String PREFIX = "p5test_" + UUID.randomUUID().toString().substring(0, 6);
    private static final String DONOR_A = PREFIX + "_donorA";
    private static final String DONOR_B = PREFIX + "_donorB";
    private static final String USER_A = PREFIX + "_userA";
    private static final String USER_B = PREFIX + "_userB";
    private static final String ADMIN_U = PREFIX + "_admin";

    private static FoodManager foodManager;
    private static DonationManager donationManager;
    private static WasteManager wasteManager;

    @BeforeAll
    static void setupManagers() {
        foodManager = new FoodManager();
        donationManager = new DonationManager();
        wasteManager = new WasteManager();
    }

    @AfterAll
    static void cleanupTestData() {
        MongoDBConnection conn = new MongoDBConnection();
        try {
            MongoDatabase db = conn.getDatabase();
            db.getCollection("FoodItems").deleteMany(Filters.regex("ownerUsername", "^" + PREFIX));
            db.getCollection("Donations").deleteMany(Filters.regex("donorUsername", "^" + PREFIX));
            db.getCollection("WasteRecords").deleteMany(Filters.regex("ownerUsername", "^" + PREFIX));
        } finally {
            conn.closeConnection();
            foodManager.closeConnection();
            donationManager.closeConnection();
            wasteManager.closeConnection();
            UserSession.logout();
        }
    }

    private void loginAs(Role role, String username) {
        User u = switch (role) {
            case ADMIN -> new AdminUser(null, "Admin " + username, username, username + "@test.local", "000", "hash", AccountStatus.ACTIVE, null, null);
            case FOOD_DONOR -> new FoodDonor(null, "Donor " + username, username, username + "@test.local", "000", "hash", AccountStatus.ACTIVE, null, null);
            case REGULAR_USER -> new RegularUser(null, "User " + username, username, username + "@test.local", "000", "hash", AccountStatus.ACTIVE, null, null);
        };
        UserSession.setCurrentUser(u);
    }

    private FoodItem createTestFood(String owner, int qty, BigDecimal price, boolean asDonor) {
        FoodItem item = new FoodItem(
                null, null, "TestRice_" + UUID.randomUUID().toString().substring(0, 4),
                "Grains", qty, "kg", LocalDate.now(), LocalDate.now().plusDays(5).toString(),
                "Pantry", FoodCondition.FRESH, price, "Test item", owner, null, null, "Available", null
        );
        if (asDonor) {
            return foodManager.addDonorSurplusFood(item);
        } else {
            foodManager.addFood(item);
            return item;
        }
    }

    @Test
    @Order(1)
    void testDonationLifecycleReservationDeductionAndSecurity() {
        // 1. Valid donation creation by Donor A
        loginAs(Role.FOOD_DONOR, DONOR_A);
        FoodItem rice = createTestFood(DONOR_A, 10, BigDecimal.valueOf(3.00), true);

        Donation d1 = donationManager.createDonation(rice.getId(), 6, "Gate 1", "Fresh bags");
        assertNotNull(d1.getDonationId());
        assertEquals(DonationStatus.AVAILABLE, d1.getDonationStatus());
        assertEquals(6, foodManager.findByIdInternal(rice.getId()).getReservedQuantity());

        // 2. Donation quantity exceeding unreserved inventory
        assertThrows(IllegalStateException.class,
                () -> donationManager.createDonation(rice.getId(), 5, "Gate 1", "Too much"));

        // 3. Duplicate inventory reservation prevention (only 4 unreserved left; reserving 5 fails)
        assertThrows(IllegalStateException.class,
                () -> donationManager.createDonation(rice.getId(), 5, "Gate 2", "Double list"));

        // 4. Donation creation from another user's food item
        loginAs(Role.FOOD_DONOR, DONOR_B);
        assertThrows(SecurityException.class,
                () -> donationManager.createDonation(rice.getId(), 1, "Gate 2", "Steal"));

        // 5. Unauthorized donor access for Regular User
        loginAs(Role.REGULAR_USER, USER_A);
        assertThrows(SecurityException.class,
                () -> donationManager.createDonation(rice.getId(), 1, "Gate 2", "Unauthorized"));

        // 6. Valid request creation by Regular User
        Donation requested = donationManager.requestDonation(d1.getDonationId(), 6, "Will pickup at 5pm");
        assertEquals(DonationStatus.REQUESTED, requested.getDonationStatus());
        assertEquals(USER_A, requested.getRequestedBy());

        // 7. Invalid status transition (AVAILABLE/REQUESTED -> COMPLETED directly)
        loginAs(Role.FOOD_DONOR, DONOR_A);
        assertThrows(IllegalStateException.class, () -> donationManager.completeDonation(d1.getDonationId()));
        assertFalse(DonationStatus.AVAILABLE.canTransitionTo(DonationStatus.COMPLETED));

        // 8. Unauthorized donor accept by Donor B
        loginAs(Role.FOOD_DONOR, DONOR_B);
        assertThrows(SecurityException.class, () -> donationManager.acceptRequest(d1.getDonationId()));

        // 9. Accept & Complete by Donor A + Inventory deduction
        loginAs(Role.FOOD_DONOR, DONOR_A);
        Donation accepted = donationManager.acceptRequest(d1.getDonationId());
        assertEquals(DonationStatus.ACCEPTED, accepted.getDonationStatus());

        Donation completed = donationManager.completeDonation(d1.getDonationId());
        assertEquals(DonationStatus.COMPLETED, completed.getDonationStatus());

        FoodItem afterComplete = foodManager.findByIdInternal(rice.getId());
        assertEquals(4, afterComplete.getQuantity());
        assertEquals(0, afterComplete.getReservedQuantity());

        // 10. Duplicate completion prevention
        assertThrows(IllegalStateException.class, () -> donationManager.completeDonation(d1.getDonationId()));

        // 11. Reservation release after cancellation
        Donation d2 = donationManager.createDonation(rice.getId(), 4, "Gate 1", "Remaining");
        assertEquals(4, foodManager.findByIdInternal(rice.getId()).getReservedQuantity());
        Donation cancelled = donationManager.cancelDonation(d2.getDonationId());
        assertEquals(DonationStatus.CANCELLED, cancelled.getDonationStatus());
        assertEquals(0, foodManager.findByIdInternal(rice.getId()).getReservedQuantity());

        // 12. Admin global access
        loginAs(Role.ADMIN, ADMIN_U);
        List<Donation> all = donationManager.getAllDonations();
        assertTrue(all.stream().anyMatch(d -> d.getDonationId().equals(d1.getDonationId())));
    }

    @Test
    @Order(2)
    void testWasteTrackingLossCalculationAndReservedProtection() {
        // 1. Financial loss calculation unit check
        assertEquals(new BigDecimal("7.50"), WasteRecord.calculateEstimatedLoss(BigDecimal.valueOf(2.50), 3));

        // 2. Setup food owned by USER_A with 5 qty, and reserve 3 via ADMIN-created donation on USER_A's item
        loginAs(Role.REGULAR_USER, USER_A);
        FoodItem apples = createTestFood(USER_A, 5, BigDecimal.valueOf(2.50), false);

        loginAs(Role.ADMIN, ADMIN_U);
        Donation reservedDon = donationManager.createDonation(apples.getId(), 3, "Lobby", "Reserved");
        assertEquals(3, foodManager.findByIdInternal(apples.getId()).getReservedQuantity());

        // 3. Reserved donation quantity protection: USER_A has 5 total, 3 reserved => max 2 can be wasted
        loginAs(Role.REGULAR_USER, USER_A);
        assertThrows(IllegalStateException.class,
                () -> wasteManager.recordWaste(apples.getId(), 3, WasteReason.SPOILED, "Exceeds unreserved"));

        // 4. Waste quantity exceeding total inventory
        assertThrows(IllegalStateException.class,
                () -> wasteManager.recordWaste(apples.getId(), 10, WasteReason.EXPIRED, "Too high"));

        // 5. Valid waste record creation + idempotency duplicate deduction prevention
        String idemKey = UUID.randomUUID().toString();
        WasteRecord w1 = wasteManager.recordWaste(apples.getId(), 2, WasteReason.SPOILED, "Bruised", idemKey);
        assertNotNull(w1.getWasteId());
        assertEquals(new BigDecimal("5.00"), w1.getEstimatedLoss());
        assertEquals(3, foodManager.findByIdInternal(apples.getId()).getQuantity());

        WasteRecord w1Retry = wasteManager.recordWaste(apples.getId(), 2, WasteReason.SPOILED, "Bruised", idemKey);
        assertEquals(w1.getWasteId(), w1Retry.getWasteId());
        assertEquals(3, foodManager.findByIdInternal(apples.getId()).getQuantity());

        // 6. Waste record for another user's food & unauthorized waste history access
        loginAs(Role.REGULAR_USER, USER_B);
        assertThrows(SecurityException.class,
                () -> wasteManager.recordWaste(apples.getId(), 1, WasteReason.OTHER, "Unauthorized"));
        assertThrows(SecurityException.class, () -> wasteManager.getAllWasteRecords());
        assertThrows(SecurityException.class, () -> wasteManager.getWasteRecordsByUser(USER_A));

        // 7. Food Donor blocked from waste tracking
        loginAs(Role.FOOD_DONOR, DONOR_A);
        assertThrows(SecurityException.class, () -> wasteManager.getMyWasteRecords());

        // 8. Admin global access & cleanup of test reservation
        loginAs(Role.ADMIN, ADMIN_U);
        assertTrue(wasteManager.getAllWasteRecords().stream().anyMatch(r -> r.getWasteId().equals(w1.getWasteId())));
        donationManager.cancelDonation(reservedDon.getDonationId());
    }
}
