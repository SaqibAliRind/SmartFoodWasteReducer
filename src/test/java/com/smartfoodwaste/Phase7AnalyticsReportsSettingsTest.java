package com.smartfoodwaste;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.AnalyticsManager;
import com.smartfoodwaste.manager.SettingsManager;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.*;
import com.smartfoodwaste.report.PDFReportGenerator;
import com.smartfoodwaste.ui.util.CsvExporter;
import com.smartfoodwaste.ui.util.NotificationHelper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Phase7AnalyticsReportsSettingsTest {

    private static final String PREFIX = "p7test_" + UUID.randomUUID().toString().substring(0, 6);
    private static final String USER_A = PREFIX + "_userA";
    private static final String USER_B = PREFIX + "_userB";
    private static final String EMAIL_A = USER_A + "@test.local";
    private static final String EMAIL_B = USER_B + "@test.local";

    private static AnalyticsManager analyticsManager;
    private static UserManager userManager;
    private static SettingsManager settingsManager;

    @TempDir
    Path tempDir;

    @BeforeAll
    static void setup() throws Exception {
        analyticsManager = new AnalyticsManager();
        userManager = new UserManager();
        settingsManager = new SettingsManager();

        userManager.registerUser(new RegularUser(
                null, "Phase7 User A", USER_A, EMAIL_A, "03001112233", "Pass@1234", AccountStatus.ACTIVE, null, null
        ));
        userManager.registerUser(new RegularUser(
                null, "Phase7 User B", USER_B, EMAIL_B, "03004445566", "Pass@1234", AccountStatus.ACTIVE, null, null
        ));
    }

    @AfterAll
    static void cleanup() {
        MongoDBConnection conn = new MongoDBConnection();
        try {
            MongoDatabase db = conn.getDatabase();
            db.getCollection("Users").deleteMany(Filters.regex("username", "^" + PREFIX));
            db.getCollection("UserSettings").deleteMany(Filters.regex("ownerUsername", "^" + PREFIX));
        } finally {
            conn.closeConnection();
            analyticsManager.closeConnection();
            userManager.closeConnection();
            settingsManager.closeConnection();
            UserSession.logout();
        }
    }

    private FoodItem food(String id, String name, String cat, int qty, String status, LocalDate purchase, LocalDate expiry, BigDecimal price) {
        return new FoodItem(
                null, id, name, cat, qty, "kg", purchase, expiry.toString(),
                "Pantry", FoodCondition.FRESH, price, "", USER_A, null, null, status, null
        );
    }

    @Test
    @Order(1)
    void testAnalyticsCalculationsDateFilteringAndEmptyData() {
        LocalDate today = LocalDate.now();
        List<FoodItem> foods = List.of(
                food("F1", "Rice", "Grains", 10, "Available", today.minusDays(2), today.plusDays(20), BigDecimal.valueOf(2.00)),
                food("F2", "Milk", "Dairy", 4, "Used", today.minusDays(1), today.plusDays(1), BigDecimal.valueOf(1.50)),
                food("F3", "Bread", "Bakery", 2, "Wasted", today.minusDays(40), today.minusDays(5), BigDecimal.valueOf(3.00))
        );

        Donation d1 = new Donation("D1", "Rice", "Donor", "000", 5, today.toString(), "Completed");
        d1.setDonationStatus(DonationStatus.COMPLETED);
        d1.setCreatedAt(LocalDateTime.now());

        WasteRecord w1 = new WasteRecord("W1", "F3", "Bread", USER_A, 2, "kg",
                WasteReason.EXPIRED, BigDecimal.valueOf(3.00), BigDecimal.valueOf(6.00), "", LocalDateTime.now());

        // All time
        AnalyticsData all = analyticsManager.computeAnalytics(foods, List.of(d1), List.of(w1), 2, new AnalyticsFilter());
        assertEquals(3, all.getTotalFoodItems());
        assertEquals(16, all.getTotalFoodQuantity());
        assertEquals(10, all.getAvailableQuantity());
        assertEquals(4, all.getUsedQuantity());
        assertEquals(2, all.getWastedQuantity());
        assertEquals(1, all.getCompletedDonations());
        assertEquals(100.0, all.getDonationCompletionRate());
        assertEquals(new BigDecimal("6.00"), all.getTotalEstimatedLoss());
        assertEquals(new BigDecimal("32.00"), all.getTotalInventoryValue());
        assertEquals(1, all.getFreshCount());
        assertEquals(1, all.getUrgentCount());
        assertEquals(1, all.getExpiredCount());

        // Date filter: LAST_7_DAYS excludes Bread (purchased 40 days ago)
        AnalyticsFilter last7 = new AnalyticsFilter();
        last7.applyPreset(DateRangePreset.LAST_7_DAYS, null, null);
        AnalyticsData filtered = analyticsManager.computeAnalytics(foods, List.of(d1), List.of(w1), 2, last7);
        assertEquals(2, filtered.getTotalFoodItems());
        assertEquals(14, filtered.getTotalFoodQuantity());

        // Invalid custom range throws
        AnalyticsFilter bad = new AnalyticsFilter();
        assertThrows(IllegalArgumentException.class,
                () -> bad.applyPreset(DateRangePreset.CUSTOM, today, today.minusDays(5)));

        // Empty data handling (no division by zero)
        AnalyticsData empty = analyticsManager.computeAnalytics(List.of(), List.of(), List.of(), 0, new AnalyticsFilter());
        assertEquals(0.0, empty.getUtilizationPercentage());
        assertEquals(0.0, empty.getDonationCompletionRate());
        assertEquals(new BigDecimal("0.00"), empty.getTotalEstimatedLoss());
    }

    @Test
    @Order(2)
    void testPdfAndCsvReportsIncludingEmptyAndEscaping() throws Exception {
        UserSession.setCurrentUser(new AdminUser(null, "Admin", "admin_p7", "a@t.local", "0", "h", AccountStatus.ACTIVE, null, null));

        // 1. PDF generation with data & empty data
        PDFReportGenerator pdfGen = new PDFReportGenerator();
        File nonEmptyPdf = tempDir.resolve("inventory.pdf").toFile();
        AnalyticsData sample = analyticsManager.computeAnalytics(
                List.of(food("F1", "Rice", "Grains", 5, "Available", LocalDate.now(), LocalDate.now().plusDays(10), BigDecimal.TEN)),
                List.of(), List.of(), 1, new AnalyticsFilter()
        );
        pdfGen.writePdfFromData(PDFReportGenerator.ReportType.FOOD_INVENTORY, sample, new AnalyticsFilter(), nonEmptyPdf);
        assertTrue(nonEmptyPdf.exists() && nonEmptyPdf.length() > 500);

        File emptyPdf = tempDir.resolve("empty.pdf").toFile();
        AnalyticsData empty = analyticsManager.computeAnalytics(List.of(), List.of(), List.of(), 0, new AnalyticsFilter());
        pdfGen.writePdfFromData(PDFReportGenerator.ReportType.COMPLETE_ADMIN, empty, new AnalyticsFilter(), emptyPdf);
        assertTrue(emptyPdf.exists() && emptyPdf.length() > 500);

        // 2. CSV export & RFC-4180 escaping
        File csvFile = tempDir.resolve("test.csv").toFile();
        CsvExporter.writeCsv(
                csvFile,
                List.of("Name", "Notes"),
                List.of(List.of("Tomato, Fresh", "Quoted \"item\" line"))
        );
        String content = Files.readString(csvFile.toPath(), StandardCharsets.UTF_8);
        assertTrue(content.contains("\"Tomato, Fresh\""));
        assertTrue(content.contains("\"Quoted \"\"item\"\" line\""));
    }

    @Test
    @Order(3)
    void testProfileAndPasswordSecurity() throws Exception {
        User userA = userManager.loginUser(USER_A, "Pass@1234");
        assertNotNull(userA);
        UserSession.setCurrentUser(userA);

        // Update own profile
        userManager.updateOwnProfile(USER_A, "Updated User A", EMAIL_A, "03009998877");
        User reloaded = userManager.loginUser(USER_A, "Pass@1234");
        assertEquals("Updated User A", reloaded.getFullName());

        // Prevent unauthorized profile update of USER_B
        assertThrows(SecurityException.class,
                () -> userManager.updateOwnProfile(USER_B, "Hacked", EMAIL_B, "000"));

        // Duplicate email validation
        assertThrows(IllegalArgumentException.class,
                () -> userManager.updateOwnProfile(USER_A, "Updated User A", EMAIL_B, "0300"));

        // Regular user cannot promote role
        assertThrows(SecurityException.class, () -> userManager.promoteUserToAdmin(EMAIL_A));

        // Password change: reject wrong current password, reject same password, accept valid change
        assertThrows(IllegalArgumentException.class,
                () -> userManager.changePassword(USER_A, "WrongPass!", "NewPass@123"));
        assertThrows(IllegalArgumentException.class,
                () -> userManager.changePassword(USER_A, "Pass@1234", "Pass@1234"));

        userManager.changePassword(USER_A, "Pass@1234", "NewPass@567");
        assertNull(userManager.loginUser(USER_A, "Pass@1234"));
        assertNotNull(userManager.loginUser(USER_A, "NewPass@567"));
    }

    @Test
    @Order(4)
    void testSettingsPersistenceCrossUserSecurityAndNotifications() throws Exception {
        User userA = userManager.loginUser(USER_A, "NewPass@567");
        UserSession.setCurrentUser(userA);

        AppSettings s = AppSettings.defaultsFor(USER_A);
        s.setDarkTheme(true);
        s.setExpiryNotifications(false);
        s.setDateFormat("dd/MM/yyyy");
        settingsManager.saveMySettings(s);

        // Reload via fresh SettingsManager to simulate restart
        SettingsManager fresh = new SettingsManager();
        try {
            AppSettings loaded = fresh.loadMySettings();
            assertTrue(loaded.isDarkTheme());
            assertFalse(loaded.isExpiryNotifications());
            assertEquals("dd/MM/yyyy", loaded.getDateFormat());

            // NotificationHelper respects disabled category
            assertFalse(NotificationHelper.isCategoryEnabled(loaded, "expiry"));
            assertTrue(NotificationHelper.isCategoryEnabled(loaded, "donation"));
        } finally {
            fresh.closeConnection();
        }

        // Cross-user settings access prevented
        assertThrows(SecurityException.class, () -> settingsManager.loadSettingsForOwner(USER_B));
    }
}
