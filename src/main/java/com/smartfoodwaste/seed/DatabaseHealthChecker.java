package com.smartfoodwaste.seed;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.WasteReason;
import com.smartfoodwaste.model.WasteRecord;
import com.smartfoodwaste.seed.SeedReport.Status;
import org.bson.Document;

import java.io.File;
import java.io.FileInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Performs Phase 2 (configuration & connection), Phase 3 (collection structure),
 * and Phase 6 (post-seed data integrity) checks against MongoDB.
 */
public class DatabaseHealthChecker {

    public static final List<String> EXPECTED_COLLECTIONS = List.of(
            "Users", "FoodItems", "Donations", "WasteRecords",
            "Recipes", "ShoppingLists", "UserSettings", "counters"
    );

    public MongoDatabase checkConfigAndConnect(SeedReport report, String envFilePath, List<MongoClient> clientHolder) {
        // 1. Project Configuration
        int javaMajor = Runtime.version().feature();
        report.getProjectConfig().put("Java Version (" + javaMajor + ")", javaMajor >= 21 ? Status.PASS : Status.FAILED);

        File pomFile = new File("pom.xml");
        report.getProjectConfig().put("Maven Configuration", pomFile.exists() ? Status.PASS : Status.FAILED);

        File envFile = new File(envFilePath);
        if (!envFile.exists() || !envFile.isFile()) {
            report.getProjectConfig().put("Environment File (.env)", Status.FAILED);
            report.getProjectConfig().put("MongoDB Configuration", Status.FAILED);
            report.addDiagnostic("Missing .env file at " + envFile.getAbsolutePath());
            return null;
        }
        report.getProjectConfig().put("Environment File (.env)", Status.PASS);

        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(envFile)) {
            props.load(fis);
        } catch (Exception ex) {
            report.getProjectConfig().put("MongoDB Configuration", Status.FAILED);
            report.addDiagnostic("Unable to read .env file: " + ex.getMessage());
            return null;
        }

        String uri = props.getProperty("MONGODB_URI");
        String dbName = props.getProperty("MONGODB_DATABASE");
        boolean uriOk = uri != null && !uri.isBlank()
                && (uri.startsWith("mongodb+srv://") || uri.startsWith("mongodb://"));
        boolean dbOk = dbName != null && !dbName.isBlank();

        if (!uriOk || !dbOk) {
            report.getProjectConfig().put("MongoDB Configuration", Status.FAILED);
            if (!uriOk) report.addDiagnostic("MONGODB_URI is missing or malformed in .env.");
            if (!dbOk) report.addDiagnostic("MONGODB_DATABASE is missing in .env.");
            return null;
        }
        report.getProjectConfig().put("MongoDB Configuration", Status.PASS);

        // 2. Database Connection, Ping, Read & Write Checks (never print URI or credentials)
        try {
            MongoClient client = MongoClients.create(uri);
            clientHolder.add(client);
            MongoDatabase db = client.getDatabase(dbName.trim());
            report.getDbConnection().put("Atlas Connection", Status.PASS);

            Document ping = db.runCommand(new Document("ping", 1));
            boolean pingOk = ping != null && ((Number) ping.getOrDefault("ok", 0)).doubleValue() == 1.0;
            report.getDbConnection().put("Database Ping (" + dbName.trim() + ")", pingOk ? Status.PASS : Status.FAILED);
            if (!pingOk) {
                report.addDiagnostic("MongoDB ping command did not return ok=1.");
                return null;
            }

            // Read check
            Set<String> names = new HashSet<>();
            db.listCollectionNames().into(names);
            report.getDbConnection().put("Read Permission", Status.PASS);

            // Safe Write + Cleanup probe in counters
            String probeId = "__health_probe__";
            MongoCollection<Document> counters = db.getCollection("counters");
            counters.deleteOne(Filters.eq("_id", probeId));
            counters.insertOne(new Document("_id", probeId).append("ts", System.currentTimeMillis()));
            counters.deleteOne(Filters.eq("_id", probeId));
            report.getDbConnection().put("Write Permission", Status.PASS);

            return db;
        } catch (Exception ex) {
            report.getDbConnection().put("Atlas Connection", Status.FAILED);
            report.addDiagnostic("MongoDB connection/permission error: " + ex.getClass().getSimpleName() + " - " + ex.getMessage());
            return null;
        }
    }

    /**
     * Validates collection presence, document schemas, and cross-collection integrity without modifying data.
     */
    public void validateDatabaseState(MongoDatabase db, SeedReport report) {
        if (db == null) {
            return;
        }
        Set<String> existing = new HashSet<>();
        db.listCollectionNames().into(existing);

        for (String col : EXPECTED_COLLECTIONS) {
            if (!existing.contains(col)) {
                report.getCollectionHealth().put(col, "WARNING (not yet created; count=0)");
            } else {
                long count = db.getCollection(col).countDocuments();
                report.getCollectionHealth().put(col, "PASS (count=" + count + ")");
            }
        }

        // Load Users
        Set<String> validUsernames = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();
        int userIssues = 0;
        for (Document u : db.getCollection("Users").find()) {
            String uname = u.getString("username");
            String email = u.getString("email");
            String hash = u.getString("passwordHash");
            String roleStr = u.getString("role");
            String statusStr = u.getString("accountStatus");

            if (uname == null || uname.isBlank()) {
                report.addIntegrityIssue("Users", String.valueOf(u.getObjectId("_id")), "Missing username");
                userIssues++;
            } else if (!validUsernames.add(uname)) {
                report.addIntegrityIssue("Users", uname, "Duplicate username");
                userIssues++;
            }
            if (email != null && !email.isBlank() && !seenEmails.add(email.toLowerCase())) {
                report.addIntegrityIssue("Users", uname, "Duplicate email: " + email);
                userIssues++;
            }
            if (hash == null || hash.isBlank()) {
                report.addIntegrityIssue("Users", uname, "Missing passwordHash");
                userIssues++;
            }
            if (roleStr != null) {
                Role parsed = Role.fromString(roleStr);
                if (parsed == null) {
                    report.addIntegrityIssue("Users", uname, "Invalid role: " + roleStr);
                    userIssues++;
                }
            }
            if (statusStr != null && AccountStatus.fromString(statusStr) == null) {
                report.addIntegrityIssue("Users", uname, "Invalid accountStatus: " + statusStr);
                userIssues++;
            }
        }

        // Load FoodItems
        Map<String, Document> foodById = new HashMap<>();
        int reqFieldIssues = 0;
        int dupIdIssues = 0;
        int ownerIssues = 0;
        int reservationIssues = 0;

        for (Document f : db.getCollection("FoodItems").find()) {
            String fid = f.getString("foodId");
            if (fid == null || fid.isBlank()) fid = f.getString("id");
            String name = f.getString("name");
            String owner = f.getString("ownerUsername");
            int qty = f.get("quantity") instanceof Number n ? n.intValue() : -1;
            int reserved = f.get("reservedQuantity") instanceof Number n ? n.intValue() : 0;

            if (name == null || name.isBlank()) {
                report.addIntegrityIssue("FoodItems", fid != null ? fid : String.valueOf(f.getObjectId("_id")), "Missing food name");
                reqFieldIssues++;
            }
            if (fid == null || fid.isBlank()) {
                report.addIntegrityIssue("FoodItems", String.valueOf(f.getObjectId("_id")), "Missing foodId");
                reqFieldIssues++;
            } else if (foodById.containsKey(fid)) {
                report.addIntegrityIssue("FoodItems", fid, "Duplicate foodId");
                dupIdIssues++;
            } else {
                foodById.put(fid, f);
            }

            if (qty < 0) {
                report.addIntegrityIssue("FoodItems", fid, "Negative or missing quantity: " + qty);
                reqFieldIssues++;
            }
            if (reserved < 0 || (qty >= 0 && reserved > qty)) {
                report.addIntegrityIssue("FoodItems", fid, "Invalid reservedQuantity=" + reserved + " vs quantity=" + qty);
                reservationIssues++;
            }
            if (owner != null && !owner.isBlank() && !validUsernames.contains(owner)) {
                report.addIntegrityIssue("FoodItems", fid, "Unknown ownerUsername: " + owner);
                ownerIssues++;
            }
            String expiry = f.getString("expiryDate");
            if (expiry == null || !isValidIsoDate(expiry)) {
                report.addIntegrityIssue("FoodItems", fid, "Invalid expiryDate: " + expiry);
                reqFieldIssues++;
            }
        }

        // Validate Donations
        Set<String> seenDonationIds = new HashSet<>();
        int donationIssues = 0;
        int foodRefIssues = 0;
        for (Document d : db.getCollection("Donations").find()) {
            String did = d.getString("donationId");
            String fid = d.getString("foodItemId");
            String donor = d.getString("donorUsername");
            String reqBy = d.getString("requestedBy");
            int qty = d.get("donationQuantity") instanceof Number n
                    ? n.intValue()
                    : (d.get("quantity") instanceof Number n2 ? n2.intValue() : -1);
            String stStr = d.getString("status");

            if (did == null || did.isBlank()) {
                report.addIntegrityIssue("Donations", String.valueOf(d.getObjectId("_id")), "Missing donationId");
                reqFieldIssues++;
            } else if (!seenDonationIds.add(did)) {
                report.addIntegrityIssue("Donations", did, "Duplicate donationId");
                dupIdIssues++;
            }
            if (qty <= 0) {
                report.addIntegrityIssue("Donations", did, "Invalid donationQuantity: " + qty);
                donationIssues++;
            }
            if (donor != null && !donor.isBlank() && !validUsernames.contains(donor)) {
                report.addIntegrityIssue("Donations", did, "Unknown donorUsername: " + donor);
                ownerIssues++;
            }
            if (reqBy != null && !reqBy.isBlank() && !validUsernames.contains(reqBy)) {
                report.addIntegrityIssue("Donations", did, "Unknown requestedBy user: " + reqBy);
                ownerIssues++;
            }
            if (fid != null && !fid.isBlank() && !foodById.containsKey(fid)) {
                report.addIntegrityIssue("Donations", did, "Broken foodItemId reference: " + fid);
                foodRefIssues++;
            }
            if (stStr == null || stStr.isBlank()) {
                report.addIntegrityIssue("Donations", did, "Missing donation status");
                donationIssues++;
            } else {
                DonationStatus ds = DonationStatus.fromString(stStr);
                if (ds == DonationStatus.REQUESTED && (reqBy == null || reqBy.isBlank())) {
                    report.addIntegrityIssue("Donations", did, "REQUESTED donation missing requestedBy");
                    donationIssues++;
                }
            }
        }

        // Validate WasteRecords
        Set<String> seenWasteIds = new HashSet<>();
        int wasteIssues = 0;
        for (Document w : db.getCollection("WasteRecords").find()) {
            String wid = w.getString("wasteId");
            String fid = w.getString("foodItemId");
            String owner = w.getString("ownerUsername");
            int qty = w.get("wastedQuantity") instanceof Number n ? n.intValue() : -1;
            double price = w.get("purchasePrice") instanceof Number n ? n.doubleValue() : 0.0;
            double loss = w.get("estimatedLoss") instanceof Number n ? n.doubleValue() : -1.0;

            if (wid == null || wid.isBlank()) {
                report.addIntegrityIssue("WasteRecords", String.valueOf(w.getObjectId("_id")), "Missing wasteId");
                reqFieldIssues++;
            } else if (!seenWasteIds.add(wid)) {
                report.addIntegrityIssue("WasteRecords", wid, "Duplicate wasteId");
                dupIdIssues++;
            }
            if (owner == null || !validUsernames.contains(owner)) {
                report.addIntegrityIssue("WasteRecords", wid, "Invalid ownerUsername: " + owner);
                ownerIssues++;
            }
            if (fid != null && !fid.isBlank() && !foodById.containsKey(fid)) {
                report.addIntegrityIssue("WasteRecords", wid, "Broken foodItemId reference: " + fid);
                foodRefIssues++;
            }
            if (qty <= 0) {
                report.addIntegrityIssue("WasteRecords", wid, "Invalid wastedQuantity: " + qty);
                wasteIssues++;
            }
            BigDecimal expectedLoss = WasteRecord.calculateEstimatedLoss(BigDecimal.valueOf(price), Math.max(0, qty));
            if (loss < 0 || Math.abs(expectedLoss.doubleValue() - loss) > 0.02) {
                report.addIntegrityIssue("WasteRecords", wid,
                        "Estimated loss mismatch: stored=" + loss + ", expected=" + expectedLoss);
                wasteIssues++;
            }
            if (WasteReason.fromString(w.getString("wasteReason")) == null) {
                report.addIntegrityIssue("WasteRecords", wid, "Invalid wasteReason");
                wasteIssues++;
            }
        }

        // Validate ShoppingLists & UserSettings ownership
        for (Document sl : db.getCollection("ShoppingLists").find()) {
            String owner = sl.getString("ownerUsername");
            if (owner == null || !validUsernames.contains(owner)) {
                report.addIntegrityIssue("ShoppingLists", sl.getString("listId"), "Invalid ownerUsername: " + owner);
                ownerIssues++;
            }
        }
        for (Document us : db.getCollection("UserSettings").find()) {
            String owner = us.getString("ownerUsername");
            if (owner == null || !validUsernames.contains(owner)) {
                report.addIntegrityIssue("UserSettings", owner, "Invalid ownerUsername: " + owner);
                ownerIssues++;
            }
        }

        report.getDataIntegrity().put("Required Fields", (reqFieldIssues + userIssues) == 0 ? Status.PASS : Status.WARNING);
        report.getDataIntegrity().put("Duplicate IDs", dupIdIssues == 0 ? Status.PASS : Status.FAILED);
        report.getDataIntegrity().put("Owner References", ownerIssues == 0 ? Status.PASS : Status.WARNING);
        report.getDataIntegrity().put("Food References", foodRefIssues == 0 ? Status.PASS : Status.WARNING);
        report.getDataIntegrity().put("Donation Consistency", donationIssues == 0 ? Status.PASS : Status.WARNING);
        report.getDataIntegrity().put("Reservation Integrity", reservationIssues == 0 ? Status.PASS : Status.FAILED);
        report.getDataIntegrity().put("Waste Calculations", wasteIssues == 0 ? Status.PASS : Status.WARNING);
    }

    private boolean isValidIsoDate(String s) {
        try {
            LocalDate.parse(s);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
