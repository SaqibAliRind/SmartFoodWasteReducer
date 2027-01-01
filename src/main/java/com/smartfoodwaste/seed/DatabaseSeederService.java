package com.smartfoodwaste.seed;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.*;
import com.smartfoodwaste.model.*;
import com.smartfoodwaste.report.PDFReportGenerator;
import com.smartfoodwaste.service.ExpiryChecker;
import com.smartfoodwaste.service.RecipeSuggestionEngine;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

/**
 * Orchestrates idempotent database seeding, dry-run simulation, and application compatibility checks.
 */
public class DatabaseSeederService {

    public static final String ADMIN_USER = "seed_admin";
    public static final String ADMIN_PASS = "SeedAdmin@2027!";
    public static final String USER_PASS = "SeedUser@2027!";
    public static final String DONOR_PASS = "SeedDonor@2027!";

    private record SeedUserSpec(String username, String fullName, String email, String phone, Role role, String password) {}
    private record SeedFoodSpec(String foodId, String name, String category, int qty, String unit,
                                int purchaseDaysAgo, int expiryDaysOffset, String location,
                                FoodCondition condition, double price, String owner, boolean donorOwned) {}
    private record SeedDonationSpec(String seedKey, String foodId, String donor, String requester,
                                    int qty, String pickup, String notes, DonationStatus targetStatus) {}
    private record SeedWasteSpec(String seedKey, String foodId, String owner, int qty, WasteReason reason, String notes) {}

    private static final List<SeedUserSpec> DEMO_USERS = List.of(
            new SeedUserSpec(ADMIN_USER, "System Seed Admin", "seed.admin@smartfoodwaste.local", "03001000001", Role.ADMIN, ADMIN_PASS),
            new SeedUserSpec("seed_user1", "Ayesha Khan", "seed.user1@smartfoodwaste.local", "03001000002", Role.REGULAR_USER, USER_PASS),
            new SeedUserSpec("seed_user2", "Bilal Ahmed", "seed.user2@smartfoodwaste.local", "03001000003", Role.REGULAR_USER, USER_PASS),
            new SeedUserSpec("seed_user3", "Sara Tariq", "seed.user3@smartfoodwaste.local", "03001000004", Role.REGULAR_USER, USER_PASS),
            new SeedUserSpec("seed_donor1", "GreenBite Bakery", "seed.donor1@smartfoodwaste.local", "03001000005", Role.FOOD_DONOR, DONOR_PASS),
            new SeedUserSpec("seed_donor2", "FreshMart Grocers", "seed.donor2@smartfoodwaste.local", "03001000006", Role.FOOD_DONOR, DONOR_PASS)
    );

    private static final List<SeedFoodSpec> DEMO_FOODS = List.of(
            // Regular User 1 (6 items covering all 4 expiry tiers)
            new SeedFoodSpec("SEED-F001", "Basmati Rice", "Grains", 10, "Kilograms (kg)", 5, 60, "Pantry", FoodCondition.FRESH, 2.50, "seed_user1", false),
            new SeedFoodSpec("SEED-F002", "Fresh Milk", "Dairy", 4, "Litres (L)", 2, 1, "Refrigerator", FoodCondition.NEAR_EXPIRY, 1.80, "seed_user1", false),
            new SeedFoodSpec("SEED-F003", "Tomatoes", "Vegetables", 8, "Pieces", 3, 4, "Refrigerator", FoodCondition.GOOD, 0.40, "seed_user1", false),
            new SeedFoodSpec("SEED-F004", "Onions", "Vegetables", 6, "Pieces", 4, 15, "Kitchen Shelf", FoodCondition.FRESH, 0.30, "seed_user1", false),
            new SeedFoodSpec("SEED-F005", "Whole Wheat Bread", "Bakery", 3, "Packets", 6, -2, "Kitchen Shelf", FoodCondition.NEAR_EXPIRY, 1.20, "seed_user1", false),
            new SeedFoodSpec("SEED-F006", "Chicken Breast", "Meat", 4, "Kilograms (kg)", 1, 2, "Freezer", FoodCondition.FRESH, 5.50, "seed_user1", false),

            // Regular User 2 (5 items)
            new SeedFoodSpec("SEED-F007", "Farm Eggs", "Dairy", 12, "Pieces", 3, 5, "Refrigerator", FoodCondition.FRESH, 0.25, "seed_user2", false),
            new SeedFoodSpec("SEED-F008", "Potatoes", "Vegetables", 10, "Pieces", 7, 25, "Pantry", FoodCondition.GOOD, 0.35, "seed_user2", false),
            new SeedFoodSpec("SEED-F009", "Cheddar Cheese", "Dairy", 3, "Packets", 5, 0, "Refrigerator", FoodCondition.NEAR_EXPIRY, 3.20, "seed_user2", false),
            new SeedFoodSpec("SEED-F010", "Orange Juice", "Beverages", 4, "Bottles", 4, -1, "Refrigerator", FoodCondition.DAMAGED, 2.00, "seed_user2", false),
            new SeedFoodSpec("SEED-F011", "Carrots", "Vegetables", 6, "Pieces", 2, 6, "Refrigerator", FoodCondition.FRESH, 0.45, "seed_user2", false),

            // Regular User 3 (5 items)
            new SeedFoodSpec("SEED-F012", "Apples", "Fruits", 12, "Pieces", 2, 10, "Refrigerator", FoodCondition.FRESH, 0.50, "seed_user3", false),
            new SeedFoodSpec("SEED-F013", "Cooking Oil", "Other", 4, "Bottles", 10, 120, "Pantry", FoodCondition.FRESH, 4.00, "seed_user3", false),
            new SeedFoodSpec("SEED-F014", "Frozen Peas", "Frozen Food", 5, "Packets", 6, 45, "Freezer", FoodCondition.FRESH, 1.90, "seed_user3", false),
            new SeedFoodSpec("SEED-F015", "Greek Yogurt", "Dairy", 4, "Packets", 4, 2, "Refrigerator", FoodCondition.NEAR_EXPIRY, 1.60, "seed_user3", false),
            new SeedFoodSpec("SEED-F016", "Salmon Fillet", "Seafood", 3, "Kilograms (kg)", 3, -3, "Freezer", FoodCondition.NEAR_EXPIRY, 8.00, "seed_user3", false),

            // Donor 1 surplus inventory (5 items)
            new SeedFoodSpec("SEED-F017", "Artisan Bread Loaves", "Bakery", 20, "Packets", 1, 3, "Storage Room", FoodCondition.FRESH, 2.20, "seed_donor1", true),
            new SeedFoodSpec("SEED-F018", "Croissant Boxes", "Bakery", 15, "Boxes", 1, 2, "Kitchen Shelf", FoodCondition.FRESH, 4.50, "seed_donor1", true),
            new SeedFoodSpec("SEED-F019", "Bagel Packs", "Bakery", 18, "Packets", 2, 5, "Pantry", FoodCondition.GOOD, 2.80, "seed_donor1", true),
            new SeedFoodSpec("SEED-F020", "Muffin Trays", "Snacks", 12, "Boxes", 1, 4, "Storage Room", FoodCondition.FRESH, 5.00, "seed_donor1", true),
            new SeedFoodSpec("SEED-F021", "Sourdough Rolls", "Bakery", 16, "Packets", 1, 6, "Pantry", FoodCondition.FRESH, 2.40, "seed_donor1", true),

            // Donor 2 surplus inventory (5 items)
            new SeedFoodSpec("SEED-F022", "Organic Bananas", "Fruits", 25, "Dozen", 1, 4, "Storage Room", FoodCondition.FRESH, 1.75, "seed_donor2", true),
            new SeedFoodSpec("SEED-F023", "Fresh Spinach", "Vegetables", 14, "Packets", 1, 2, "Refrigerator", FoodCondition.NEAR_EXPIRY, 1.50, "seed_donor2", true),
            new SeedFoodSpec("SEED-F024", "Red Lentils", "Grains", 30, "Kilograms (kg)", 5, 180, "Pantry", FoodCondition.FRESH, 2.10, "seed_donor2", true),
            new SeedFoodSpec("SEED-F025", "Canned Beans", "Other", 24, "Boxes", 10, 240, "Storage Room", FoodCondition.FRESH, 1.30, "seed_donor2", true),
            new SeedFoodSpec("SEED-F026", "Mixed Salad Greens", "Vegetables", 12, "Packets", 1, 3, "Refrigerator", FoodCondition.GOOD, 2.00, "seed_donor2", true)
    );

    private static final List<SeedDonationSpec> DEMO_DONATIONS = List.of(
            new SeedDonationSpec("SEED-D001", "SEED-F017", "seed_donor1", null, 5, "GreenBite Counter A", "Fresh morning loaves", DonationStatus.AVAILABLE),
            new SeedDonationSpec("SEED-D002", "SEED-F019", "seed_donor1", null, 4, "GreenBite Counter A", "Assorted bagels", DonationStatus.AVAILABLE),
            new SeedDonationSpec("SEED-D003", "SEED-F022", "seed_donor2", null, 6, "FreshMart Dock 2", "Ripe bananas", DonationStatus.AVAILABLE),
            new SeedDonationSpec("SEED-D004", "SEED-F018", "seed_donor1", "seed_user1", 3, "GreenBite Counter B", "Pickup at 4 PM", DonationStatus.REQUESTED),
            new SeedDonationSpec("SEED-D005", "SEED-F023", "seed_donor2", "seed_user2", 4, "FreshMart Dock 1", "Community kitchen", DonationStatus.REQUESTED),
            new SeedDonationSpec("SEED-D006", "SEED-F020", "seed_donor1", "seed_user3", 4, "GreenBite Counter A", "Evening pickup", DonationStatus.ACCEPTED),
            new SeedDonationSpec("SEED-D007", "SEED-F024", "seed_donor2", "seed_user1", 5, "FreshMart Dock 2", "Confirmed bulk rice/lentils", DonationStatus.ACCEPTED),
            new SeedDonationSpec("SEED-D008", "SEED-F021", "seed_donor1", "seed_user2", 4, "GreenBite Counter A", "Delivered cleanly", DonationStatus.COMPLETED),
            new SeedDonationSpec("SEED-D009", "SEED-F025", "seed_donor2", "seed_user3", 6, "FreshMart Dock 1", "Completed pantry share", DonationStatus.COMPLETED),
            new SeedDonationSpec("SEED-D010", "SEED-F026", "seed_donor2", "seed_user1", 3, "FreshMart Dock 1", "Completed greens", DonationStatus.COMPLETED),
            new SeedDonationSpec("SEED-D011", "SEED-F017", "seed_donor1", "seed_user2", 2, "GreenBite Counter A", "Duplicate slot rejected", DonationStatus.REJECTED),
            new SeedDonationSpec("SEED-D012", "SEED-F019", "seed_donor1", null, 2, "GreenBite Counter A", "Cancelled by donor", DonationStatus.CANCELLED)
    );

    private static final List<SeedWasteSpec> DEMO_WASTE = List.of(
            new SeedWasteSpec("SEED-W001", "SEED-F005", "seed_user1", 1, WasteReason.EXPIRED, "Passed best-before date"),
            new SeedWasteSpec("SEED-W002", "SEED-F002", "seed_user1", 1, WasteReason.SPOILED, "Soured in fridge"),
            new SeedWasteSpec("SEED-W003", "SEED-F003", "seed_user1", 2, WasteReason.LEFTOVER, "Unused salad prep"),
            new SeedWasteSpec("SEED-W004", "SEED-F006", "seed_user1", 1, WasteReason.OVERCOOKED, "Burnt dinner batch"),
            new SeedWasteSpec("SEED-W005", "SEED-F010", "seed_user2", 1, WasteReason.DAMAGED, "Broken seal"),
            new SeedWasteSpec("SEED-W006", "SEED-F009", "seed_user2", 1, WasteReason.EXPIRED, "Expired cheese"),
            new SeedWasteSpec("SEED-W007", "SEED-F008", "seed_user2", 2, WasteReason.SPOILED, "Sprouted potatoes"),
            new SeedWasteSpec("SEED-W008", "SEED-F016", "seed_user3", 1, WasteReason.EXPIRED, "Past freeze limit"),
            new SeedWasteSpec("SEED-W009", "SEED-F015", "seed_user3", 1, WasteReason.CONTAMINATED, "Cross-contact"),
            new SeedWasteSpec("SEED-W010", "SEED-F012", "seed_user3", 2, WasteReason.OTHER, "Bruised apples")
    );

    public void seed(MongoDatabase db, SeedReport report, boolean dryRun) {
        report.setSeedExecuted(true);
        report.setDryRun(dryRun);

        try {
            seedUsers(db, report, dryRun);
            seedFoods(db, report, dryRun);
            seedDonations(db, report, dryRun);
            seedWaste(db, report, dryRun);
            seedShoppingLists(db, report, dryRun);
            seedRecipes(db, report, dryRun);
            seedSettings(db, report, dryRun);
        } finally {
            UserSession.logout();
        }
    }

    private void seedUsers(MongoDatabase db, SeedReport report, boolean dryRun) {
        UserManager um = new UserManager();
        try {
            for (SeedUserSpec spec : DEMO_USERS) {
                boolean exists = db.getCollection("Users")
                        .countDocuments(Filters.or(
                                Filters.eq("username", spec.username()),
                                Filters.eq("email", spec.email())
                        )) > 0;
                if (exists) {
                    report.incUsers(0, 1, 0);
                    continue;
                }
                if (dryRun) {
                    report.incUsers(1, 0, 0);
                    continue;
                }
                try {
                    User u = switch (spec.role()) {
                        case ADMIN -> new AdminUser(null, spec.fullName(), spec.username(), spec.email(), spec.phone(), spec.password(), AccountStatus.ACTIVE, null, null);
                        case FOOD_DONOR -> new FoodDonor(null, spec.fullName(), spec.username(), spec.email(), spec.phone(), spec.password(), AccountStatus.ACTIVE, null, null);
                        case REGULAR_USER -> new RegularUser(null, spec.fullName(), spec.username(), spec.email(), spec.phone(), spec.password(), AccountStatus.ACTIVE, null, null);
                    };
                    if (spec.role() == Role.ADMIN) {
                        // Public registration blocks ADMIN, so register and promote via direct safe update or admin session
                        u.setRole(Role.REGULAR_USER.getDbValue());
                        um.registerUser(u);
                        db.getCollection("Users").updateOne(
                                Filters.eq("username", spec.username()),
                                Updates.set("role", Role.ADMIN.getDbValue())
                        );
                    } else {
                        um.registerUser(u);
                    }
                    report.incUsers(1, 0, 0);
                } catch (Exception ex) {
                    report.incUsers(0, 0, 1);
                    report.addDiagnostic("Failed to seed user " + spec.username() + ": " + ex.getMessage());
                }
            }
        } finally {
            um.closeConnection();
        }
    }

    private void seedFoods(MongoDatabase db, SeedReport report, boolean dryRun) {
        FoodManager fm = new FoodManager();
        try {
            for (SeedFoodSpec spec : DEMO_FOODS) {
                boolean exists = db.getCollection("FoodItems")
                        .countDocuments(Filters.or(Filters.eq("foodId", spec.foodId()), Filters.eq("id", spec.foodId()))) > 0;
                if (exists) {
                    report.incFoods(0, 1, 0);
                    continue;
                }
                if (dryRun) {
                    report.incFoods(1, 0, 0);
                    continue;
                }
                try {
                    impersonateSeedUser(spec.owner());
                    LocalDate purchase = LocalDate.now().minusDays(spec.purchaseDaysAgo());
                    LocalDate expiry = LocalDate.now().plusDays(spec.expiryDaysOffset());
                    FoodItem item = new FoodItem(
                            null, spec.foodId(), spec.name(), spec.category(), spec.qty(),
                            spec.unit(), purchase, expiry.toString(), spec.location(),
                            spec.condition(), BigDecimal.valueOf(spec.price()),
                            "Seeded demo record", spec.owner(), null, null, "Available", null
                    );
                    if (spec.donorOwned()) {
                        fm.addDonorSurplusFood(item);
                    } else {
                        fm.addFood(item);
                    }
                    report.incFoods(1, 0, 0);
                } catch (Exception ex) {
                    report.incFoods(0, 0, 1);
                    report.addDiagnostic("Failed to seed food " + spec.foodId() + ": " + ex.getMessage());
                }
            }
        } finally {
            fm.closeConnection();
        }
    }

    private void seedDonations(MongoDatabase db, SeedReport report, boolean dryRun) {
        DonationManager dm = new DonationManager();
        try {
            for (SeedDonationSpec spec : DEMO_DONATIONS) {
                boolean exists = db.getCollection("Donations").countDocuments(Filters.eq("seedKey", spec.seedKey())) > 0;
                if (exists) {
                    report.incDonations(0, 1, 0);
                    continue;
                }
                if (dryRun) {
                    report.incDonations(1, 0, 0);
                    continue;
                }
                try {
                    impersonateSeedUser(spec.donor());
                    Donation created = dm.createDonation(spec.foodId(), spec.qty(), spec.pickup(), spec.notes());
                    String did = created.getDonationId();
                    db.getCollection("Donations").updateOne(
                            Filters.eq("donationId", did),
                            Updates.set("seedKey", spec.seedKey())
                    );

                    switch (spec.targetStatus()) {
                        case AVAILABLE -> { /* done */ }
                        case CANCELLED -> dm.cancelDonation(did);
                        case REQUESTED -> {
                            impersonateSeedUser(spec.requester());
                            dm.requestDonation(did, spec.qty(), spec.notes());
                        }
                        case REJECTED -> {
                            impersonateSeedUser(spec.requester());
                            dm.requestDonation(did, spec.qty(), spec.notes());
                            impersonateSeedUser(spec.donor());
                            dm.rejectRequest(did);
                        }
                        case ACCEPTED -> {
                            impersonateSeedUser(spec.requester());
                            dm.requestDonation(did, spec.qty(), spec.notes());
                            impersonateSeedUser(spec.donor());
                            dm.acceptRequest(did);
                        }
                        case COMPLETED -> {
                            impersonateSeedUser(spec.requester());
                            dm.requestDonation(did, spec.qty(), spec.notes());
                            impersonateSeedUser(spec.donor());
                            dm.acceptRequest(did);
                            dm.completeDonation(did);
                        }
                    }
                    report.incDonations(1, 0, 0);
                } catch (Exception ex) {
                    report.incDonations(0, 0, 1);
                    report.addDiagnostic("Failed to seed donation " + spec.seedKey() + ": " + ex.getMessage());
                }
            }
        } finally {
            dm.closeConnection();
        }
    }

    private void seedWaste(MongoDatabase db, SeedReport report, boolean dryRun) {
        WasteManager wm = new WasteManager();
        try {
            for (SeedWasteSpec spec : DEMO_WASTE) {
                boolean exists = db.getCollection("WasteRecords").countDocuments(Filters.eq("idempotencyKey", spec.seedKey())) > 0;
                if (exists) {
                    report.incWaste(0, 1, 0);
                    continue;
                }
                if (dryRun) {
                    report.incWaste(1, 0, 0);
                    continue;
                }
                try {
                    impersonateSeedUser(spec.owner());
                    wm.recordWaste(spec.foodId(), spec.qty(), spec.reason(), spec.notes(), spec.seedKey());
                    report.incWaste(1, 0, 0);
                } catch (Exception ex) {
                    report.incWaste(0, 0, 1);
                    report.addDiagnostic("Failed to seed waste " + spec.seedKey() + ": " + ex.getMessage());
                }
            }
        } finally {
            wm.closeConnection();
        }
    }

    private void seedShoppingLists(MongoDatabase db, SeedReport report, boolean dryRun) {
        ShoppingListManager slm = new ShoppingListManager();
        try {
            List<String> regularUsers = List.of("seed_user1", "seed_user2", "seed_user3");
            for (String uname : regularUsers) {
                boolean exists = db.getCollection("ShoppingLists").countDocuments(Filters.eq("ownerUsername", uname)) > 0;
                if (exists) {
                    report.incShopping(0, 1, 0);
                    continue;
                }
                if (dryRun) {
                    report.incShopping(1, 0, 0);
                    continue;
                }
                try {
                    impersonateSeedUser(uname);
                    ShoppingList list = slm.addManualItem("Olive Oil", 1, "Bottles");
                    slm.addManualItem("Garlic", 2, "Packets");
                    slm.addMissingIngredients("REC-0001", List.of(new RecipeIngredient("Carrot", 2, "Pieces")));
                    // Mark first item purchased
                    if (!list.getItems().isEmpty()) {
                        slm.markItemPurchased(list.getItems().get(0).getItemId(), true);
                    }
                    report.incShopping(1, 0, 0);
                } catch (Exception ex) {
                    report.incShopping(0, 0, 1);
                    report.addDiagnostic("Failed to seed shopping list for " + uname + ": " + ex.getMessage());
                }
            }
        } finally {
            slm.closeConnection();
        }
    }

    private void seedRecipes(MongoDatabase db, SeedReport report, boolean dryRun) {
        RecipeManager rm = new RecipeManager();
        try {
            long before = db.getCollection("Recipes").countDocuments();
            if (dryRun) {
                List<Recipe> defaults = RecipeManager.buildDefaultCatalogue();
                int wouldInsert = 0;
                int skipped = 0;
                for (Recipe r : defaults) {
                    if (db.getCollection("Recipes").countDocuments(Filters.eq("recipeId", r.getRecipeId())) == 0) {
                        wouldInsert++;
                    } else {
                        skipped++;
                    }
                }
                report.incRecipes(wouldInsert, skipped);
                return;
            }
            rm.seedDefaultRecipesIfAbsent();
            long after = db.getCollection("Recipes").countDocuments();
            int inserted = (int) Math.max(0, after - before);
            int skipped = Math.max(0, RecipeManager.buildDefaultCatalogue().size() - inserted);
            report.incRecipes(inserted, skipped);
        } finally {
            rm.closeConnection();
        }
    }

    private void seedSettings(MongoDatabase db, SeedReport report, boolean dryRun) {
        SettingsManager sm = new SettingsManager();
        try {
            for (SeedUserSpec spec : DEMO_USERS) {
                boolean exists = db.getCollection("UserSettings").countDocuments(Filters.eq("ownerUsername", spec.username())) > 0;
                if (exists) {
                    report.incSettings(0, 1, 0);
                    continue;
                }
                if (dryRun) {
                    report.incSettings(1, 0, 0);
                    continue;
                }
                try {
                    impersonateSeedUser(spec.username());
                    AppSettings s = AppSettings.defaultsFor(spec.username());
                    s.setDarkTheme("seed_donor1".equals(spec.username()));
                    sm.saveMySettings(s);
                    report.incSettings(1, 0, 0);
                } catch (Exception ex) {
                    report.incSettings(0, 0, 1);
                    report.addDiagnostic("Failed to seed settings for " + spec.username() + ": " + ex.getMessage());
                }
            }
        } finally {
            sm.closeConnection();
        }
    }

    /**
     * Phase 7: Exercises real authentication, RBAC, and manager flows with seeded accounts.
     */
    public void runCompatibilityChecks(SeedReport report) {
        UserManager um = new UserManager();
        FoodManager fm = new FoodManager();
        DonationManager dm = new DonationManager();
        WasteManager wm = new WasteManager();
        RecipeSuggestionEngine re = new RecipeSuggestionEngine();
        ShoppingListManager slm = new ShoppingListManager();
        AnalyticsManager am = new AnalyticsManager();
        SettingsManager sm = new SettingsManager();

        try {
            // 1. Admin Login & Global Checks
            User admin = um.loginUser(ADMIN_USER, ADMIN_PASS);
            if (admin != null && admin.getRoleEnum() == Role.ADMIN) {
                UserSession.setCurrentUser(admin);
                report.getCompatibilityChecks().put("Admin Login & Session", "PASS");
                AnalyticsData adminData = am.loadAnalytics(new AnalyticsFilter());
                report.getCompatibilityChecks().put("Analytics Aggregation (Admin)", "PASS (items=" + adminData.getTotalFoodItems() + ")");

                File tmpPdf = Files.createTempFile("seed_compat_", ".pdf").toFile();
                tmpPdf.deleteOnExit();
                new PDFReportGenerator().generateReport(PDFReportGenerator.ReportType.COMPLETE_ADMIN, new AnalyticsFilter(), tmpPdf);
                report.getCompatibilityChecks().put("PDF Report Generation", tmpPdf.length() > 500 ? "PASS" : "FAILED");
            } else {
                report.getCompatibilityChecks().put("Admin Login & Session", "FAILED (seed_admin not found or invalid)");
            }

            // 2. Regular User Login & Owner Isolation
            User reg = um.loginUser("seed_user1", USER_PASS);
            if (reg != null && reg.getRoleEnum() == Role.REGULAR_USER) {
                UserSession.setCurrentUser(reg);
                List<FoodItem> ownFoods = fm.getAllFood();
                boolean ownerIsolated = ownFoods.stream().allMatch(f -> "seed_user1".equals(f.getOwnerUsername()));
                long expiryCheckCount = ownFoods.stream().filter(f -> ExpiryChecker.getExpiryStatus(f) != null).count();
                List<RecipeSuggestion> recipes = re.getScoredSuggestions();
                ShoppingList sl = slm.getOrCreateMyShoppingList();
                List<WasteRecord> waste = wm.getMyWasteRecords();
                AppSettings settings = sm.loadMySettings();

                report.getCompatibilityChecks().put("Regular User Login & Isolation", ownerIsolated ? "PASS" : "FAILED");
                report.getCompatibilityChecks().put("Expiry Tracking Engine", expiryCheckCount == ownFoods.size() ? "PASS" : "FAILED");
                report.getCompatibilityChecks().put("Recipe Suggestions", !recipes.isEmpty() ? "PASS (" + recipes.size() + " matched)" : "WARNING");
                report.getCompatibilityChecks().put("Shopping List Persistence", sl != null && !sl.getItems().isEmpty() ? "PASS" : "WARNING");
                report.getCompatibilityChecks().put("Waste Tracking", !waste.isEmpty() ? "PASS (" + waste.size() + " records)" : "WARNING");
                report.getCompatibilityChecks().put("User Settings Persistence", settings != null ? "PASS" : "FAILED");
            } else {
                report.getCompatibilityChecks().put("Regular User Login & Isolation", "FAILED");
            }

            // 3. Food Donor Login & Donation Workflow
            User donor = um.loginUser("seed_donor1", DONOR_PASS);
            if (donor != null && donor.getRoleEnum() == Role.FOOD_DONOR) {
                UserSession.setCurrentUser(donor);
                List<Donation> myDons = dm.getMyDonations();
                report.getCompatibilityChecks().put("Food Donor Login & Donations", !myDons.isEmpty() ? "PASS (" + myDons.size() + " listings)" : "WARNING");
            } else {
                report.getCompatibilityChecks().put("Food Donor Login & Donations", "FAILED");
            }

            report.getCompatibilityChecks().put("JavaFX Visual Screens", "MANUAL VERIFICATION REQUIRED (launch mvn javafx:run)");
        } catch (Exception ex) {
            report.getCompatibilityChecks().put("Compatibility Suite", "FAILED: " + ex.getMessage());
        } finally {
            UserSession.logout();
            um.closeConnection();
            fm.closeConnection();
            dm.closeConnection();
            wm.closeConnection();
            re.closeConnection();
            slm.closeConnection();
            am.closeConnection();
            sm.closeConnection();
        }
    }

    private void impersonateSeedUser(String username) {
        SeedUserSpec spec = DEMO_USERS.stream()
                .filter(u -> u.username().equals(username))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown seed user: " + username));
        User u = switch (spec.role()) {
            case ADMIN -> new AdminUser(null, spec.fullName(), spec.username(), spec.email(), spec.phone(), "seed", AccountStatus.ACTIVE, null, null);
            case FOOD_DONOR -> new FoodDonor(null, spec.fullName(), spec.username(), spec.email(), spec.phone(), "seed", AccountStatus.ACTIVE, null, null);
            case REGULAR_USER -> new RegularUser(null, spec.fullName(), spec.username(), spec.email(), spec.phone(), "seed", AccountStatus.ACTIVE, null, null);
        };
        UserSession.setCurrentUser(u);
    }
}
