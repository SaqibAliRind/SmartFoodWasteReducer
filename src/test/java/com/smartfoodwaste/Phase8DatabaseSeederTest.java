package com.smartfoodwaste;

import com.mongodb.client.FindIterable;
import com.mongodb.client.ListCollectionNamesIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoIterable;
import com.smartfoodwaste.model.*;
import com.smartfoodwaste.seed.DatabaseHealthChecker;
import com.smartfoodwaste.seed.SeedReport;
import com.smartfoodwaste.seed.SeedReport.Status;
import com.smartfoodwaste.service.ExpiryChecker;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class Phase8DatabaseSeederTest {

    @TempDir
    Path tempDir;

    @Test
    void testConnectionFailureHandlingForMissingAndInvalidEnv() throws Exception {
        DatabaseHealthChecker checker = new DatabaseHealthChecker();
        List<MongoClient> clients = new ArrayList<>();

        // Missing .env
        SeedReport missingReport = new SeedReport();
        MongoDatabase db1 = checker.checkConfigAndConnect(missingReport, tempDir.resolve("missing.env").toString(), clients);
        assertNull(db1);
        assertTrue(missingReport.hasConnectionFailure());
        assertEquals(Status.FAILED, missingReport.getProjectConfig().get("Environment File (.env)"));
        assertEquals("FAILED", missingReport.getOverallStatus());

        // Invalid URI in .env
        Path badEnv = tempDir.resolve("bad.env");
        Files.writeString(badEnv, "MONGODB_URI=invalid_uri\nMONGODB_DATABASE=\n");
        SeedReport badReport = new SeedReport();
        MongoDatabase db2 = checker.checkConfigAndConnect(badReport, badEnv.toString(), clients);
        assertNull(db2);
        assertEquals(Status.FAILED, badReport.getProjectConfig().get("MongoDB Configuration"));
    }

    @Test
    void testValidationDetectsMissingFieldsInvalidRefsReservedOverflowAndWasteMismatch() {
        Map<String, List<Document>> store = new LinkedHashMap<>();
        store.put("Users", List.of(
                new Document("username", "u1").append("email", "u1@test.local").append("passwordHash", "abc").append("role", "User").append("accountStatus", "ACTIVE")
        ));
        store.put("FoodItems", List.of(
                new Document("foodId", "F1").append("name", "Rice").append("quantity", 5).append("reservedQuantity", 8) // invalid reserved > qty
                        .append("ownerUsername", "missing_user").append("expiryDate", "not-a-date"),
                new Document("foodId", "F1").append("name", "").append("quantity", -2).append("ownerUsername", "u1").append("expiryDate", "2027-05-01") // dup ID + missing name + neg qty
        ));
        store.put("Donations", List.of(
                new Document("donationId", "D1").append("foodItemId", "MISSING_FOOD").append("donorUsername", "u1")
                        .append("donationQuantity", 0).append("status", "REQUESTED") // missing requestedBy + qty 0 + broken food ref
        ));
        store.put("WasteRecords", List.of(
                new Document("wasteId", "W1").append("foodItemId", "MISSING_FOOD").append("ownerUsername", "u1")
                        .append("wastedQuantity", 2).append("purchasePrice", 3.0).append("estimatedLoss", 99.0).append("wasteReason", "EXPIRED") // loss mismatch
        ));
        store.put("Recipes", List.of());
        store.put("ShoppingLists", List.of(new Document("listId", "SL-1").append("ownerUsername", "ghost_user")));
        store.put("UserSettings", List.of(new Document("ownerUsername", "ghost_user")));
        store.put("counters", List.of());

        MongoDatabase fakeDb = createInMemoryDb(store);
        SeedReport report = new SeedReport();
        new DatabaseHealthChecker().validateDatabaseState(fakeDb, report);

        assertEquals(Status.FAILED, report.getDataIntegrity().get("Duplicate IDs"));
        assertEquals(Status.FAILED, report.getDataIntegrity().get("Reservation Integrity"));
        assertEquals(Status.WARNING, report.getDataIntegrity().get("Required Fields"));
        assertEquals(Status.WARNING, report.getDataIntegrity().get("Owner References"));
        assertEquals(Status.WARNING, report.getDataIntegrity().get("Food References"));
        assertEquals(Status.WARNING, report.getDataIntegrity().get("Donation Consistency"));
        assertEquals(Status.WARNING, report.getDataIntegrity().get("Waste Calculations"));
        assertFalse(report.getIntegrityIssues().isEmpty());
    }

    @Test
    void testValidStatePassesAllIntegrityChecks() {
        Map<String, List<Document>> store = new LinkedHashMap<>();
        store.put("Users", List.of(
                new Document("username", "u1").append("email", "u1@test.local").append("passwordHash", "h").append("role", "User").append("accountStatus", "ACTIVE"),
                new Document("username", "d1").append("email", "d1@test.local").append("passwordHash", "h").append("role", "Food Donor").append("accountStatus", "ACTIVE")
        ));
        store.put("FoodItems", List.of(
                new Document("foodId", "F1").append("name", "Bread").append("quantity", 10).append("reservedQuantity", 4)
                        .append("ownerUsername", "d1").append("expiryDate", LocalDate.now().plusDays(5).toString())
        ));
        store.put("Donations", List.of(
                new Document("donationId", "DON-1").append("foodItemId", "F1").append("donorUsername", "d1")
                        .append("requestedBy", "u1").append("donationQuantity", 4).append("status", "REQUESTED")
        ));
        store.put("WasteRecords", List.of(
                new Document("wasteId", "WST-1").append("foodItemId", "F1").append("ownerUsername", "u1")
                        .append("wastedQuantity", 2).append("purchasePrice", 2.50).append("estimatedLoss", 5.00).append("wasteReason", "SPOILED")
        ));
        store.put("Recipes", List.of(new Document("recipeId", "REC-0001")));
        store.put("ShoppingLists", List.of(new Document("listId", "SL-1").append("ownerUsername", "u1")));
        store.put("UserSettings", List.of(new Document("ownerUsername", "u1")));
        store.put("counters", List.of());

        MongoDatabase fakeDb = createInMemoryDb(store);
        SeedReport report = new SeedReport();
        new DatabaseHealthChecker().validateDatabaseState(fakeDb, report);

        assertTrue(report.getIntegrityIssues().isEmpty());
        assertEquals("SUCCESS", report.getOverallStatus());
    }

    @Test
    void testDryRunReportDuplicatePreventionFinancialLossExpiryAndDonationLifecycle() {
        // Dry-run report formatting
        SeedReport r = new SeedReport();
        r.setSeedExecuted(true);
        r.setDryRun(true);
        r.setVerifyExecuted(true);
        r.setDuplicatePreventionVerified(true);
        r.incUsers(6, 0, 0);
        r.incFoods(26, 0, 0);
        String text = r.formatTerminalReport();
        assertTrue(text.contains("DRY-RUN"));
        assertTrue(text.contains("Duplicate Prevention: PASS"));

        // Financial loss calculation
        assertEquals(new BigDecimal("12.50"), WasteRecord.calculateEstimatedLoss(BigDecimal.valueOf(2.50), 5));

        // Expiry status validation
        FoodItem urgent = new FoodItem("E1", "Milk", "Dairy", 2, LocalDate.now().plusDays(1).toString(), "Available");
        assertEquals(ExpiryStatus.URGENT, ExpiryChecker.getExpiryStatus(urgent));
        FoodItem expired = new FoodItem("E2", "Bread", "Bakery", 2, LocalDate.now().minusDays(1).toString(), "Available");
        assertEquals(ExpiryStatus.EXPIRED, ExpiryChecker.getExpiryStatus(expired));

        // Donation lifecycle consistency
        assertTrue(DonationStatus.AVAILABLE.canTransitionTo(DonationStatus.REQUESTED));
        assertTrue(DonationStatus.REQUESTED.canTransitionTo(DonationStatus.ACCEPTED));
        assertTrue(DonationStatus.ACCEPTED.canTransitionTo(DonationStatus.COMPLETED));
        assertFalse(DonationStatus.COMPLETED.canTransitionTo(DonationStatus.CANCELLED));
        assertFalse(DonationStatus.AVAILABLE.canTransitionTo(DonationStatus.COMPLETED));
    }

    @SuppressWarnings("unchecked")
    private MongoDatabase createInMemoryDb(Map<String, List<Document>> store) {
        return (MongoDatabase) Proxy.newProxyInstance(
                MongoDatabase.class.getClassLoader(),
                new Class<?>[]{MongoDatabase.class},
                (proxy, method, args) -> {
                    if ("listCollectionNames".equals(method.getName())) {
                        return Proxy.newProxyInstance(
                                ListCollectionNamesIterable.class.getClassLoader(),
                                new Class<?>[]{ListCollectionNamesIterable.class},
                                (p2, m2, a2) -> {
                                    if ("into".equals(m2.getName()) && a2[0] instanceof Collection col) {
                                        col.addAll(store.keySet());
                                        return col;
                                    }
                                    return null;
                                }
                        );
                    }
                    if ("getCollection".equals(method.getName())) {
                        String colName = (String) args[0];
                        List<Document> docs = store.getOrDefault(colName, List.of());
                        return createFakeCollection(docs);
                    }
                    return null;
                }
        );
    }

    @SuppressWarnings("unchecked")
    private MongoCollection<Document> createFakeCollection(List<Document> docs) {
        return (MongoCollection<Document>) Proxy.newProxyInstance(
                MongoCollection.class.getClassLoader(),
                new Class<?>[]{MongoCollection.class},
                (proxy, method, args) -> {
                    if ("countDocuments".equals(method.getName())) {
                        return (long) docs.size();
                    }
                    if ("find".equals(method.getName())) {
                        return Proxy.newProxyInstance(
                                FindIterable.class.getClassLoader(),
                                new Class<?>[]{FindIterable.class},
                                (p2, m2, a2) -> {
                                    if ("iterator".equals(m2.getName())) {
                                        Iterator<Document> it = docs.iterator();
                                        return Proxy.newProxyInstance(
                                                MongoCursor.class.getClassLoader(),
                                                new Class<?>[]{MongoCursor.class},
                                                (p3, m3, a3) -> switch (m3.getName()) {
                                                    case "hasNext" -> it.hasNext();
                                                    case "next" -> it.next();
                                                    default -> null;
                                                }
                                        );
                                    }
                                    return null;
                                }
                        );
                    }
                    return null;
                }
        );
    }
}
