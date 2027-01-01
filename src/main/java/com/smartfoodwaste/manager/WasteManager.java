package com.smartfoodwaste.manager;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.WasteReason;
import com.smartfoodwaste.model.WasteRecord;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages food waste tracking, proportional financial loss calculation, and atomic inventory deduction.
 */
public class WasteManager {

    private final MongoDBConnection connection;
    private final MongoCollection<Document> wasteCollection;
    private final MongoCollection<Document> counterCollection;
    private final FoodManager foodManager;

    public WasteManager() {
        this.connection = new MongoDBConnection();
        MongoDatabase database = connection.getDatabase();
        this.wasteCollection = database.getCollection("WasteRecords");
        this.counterCollection = database.getCollection("counters");
        this.foodManager = new FoodManager();
    }

    private void requireWasteAccess() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isFoodDonor()) {
            throw new SecurityException("Access Denied! Food Donors cannot access waste tracking.");
        }
    }

    public String generateNextWasteId() {
        Document updated = counterCollection.findOneAndUpdate(
                Filters.eq("_id", "waste_id"),
                Updates.inc("seq", 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
        long seq = updated != null && updated.get("seq") != null ? ((Number) updated.get("seq")).longValue() : 1L;
        String candidate = String.format("WST-%04d", seq);
        while (wasteCollection.countDocuments(Filters.eq("wasteId", candidate)) > 0) {
            updated = counterCollection.findOneAndUpdate(
                    Filters.eq("_id", "waste_id"),
                    Updates.inc("seq", 1L),
                    new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
            );
            seq = updated != null && updated.get("seq") != null ? ((Number) updated.get("seq")).longValue() : seq + 1;
            candidate = String.format("WST-%04d", seq);
        }
        return candidate;
    }

    /**
     * Records food waste for an owned food item, atomically deducting unreserved inventory.
     */
    public WasteRecord recordWaste(String foodItemId, int wastedQuantity, WasteReason reason, String notes) {
        return recordWaste(foodItemId, wastedQuantity, reason, notes, null);
    }

    /**
     * Records food waste with optional idempotency key to prevent duplicate deductions on retries.
     */
    public WasteRecord recordWaste(String foodItemId, int wastedQuantity, WasteReason reason,
                                   String notes, String idempotencyKey) {
        requireWasteAccess();
        if (foodItemId == null || foodItemId.isBlank()) {
            throw new IllegalArgumentException("Please select a food item.");
        }
        if (wastedQuantity <= 0) {
            throw new IllegalArgumentException("Wasted quantity must be greater than zero.");
        }
        if (reason == null) {
            throw new IllegalArgumentException("Waste reason is required.");
        }

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Document existing = wasteCollection.find(Filters.eq("idempotencyKey", idempotencyKey.trim())).first();
            if (existing != null) {
                return mapDocument(existing);
            }
        }

        FoodItem item = foodManager.findByIdInternal(foodItemId.trim());
        if (item == null) {
            throw new IllegalArgumentException("Food item not found: " + foodItemId);
        }

        String currentUsername = UserSession.getCurrentUser().getUsername();
        String ownerUsername = item.getOwnerUsername();
        if (!UserSession.isAdmin() && !currentUsername.equals(ownerUsername)) {
            throw new SecurityException("Access Denied! You can only record waste for your own food items.");
        }
        if (ownerUsername == null || ownerUsername.isBlank()) {
            ownerUsername = currentUsername;
        }

        // Atomic unreserved deduction (protects reserved donation quantities)
        FoodItem updatedItem = foodManager.deductForWaste(item.getId(), ownerUsername, wastedQuantity);

        BigDecimal unitPrice = updatedItem.getPurchasePrice() != null ? updatedItem.getPurchasePrice() : BigDecimal.ZERO;
        BigDecimal estimatedLoss = WasteRecord.calculateEstimatedLoss(unitPrice, wastedQuantity);
        String wasteId = generateNextWasteId();

        WasteRecord record = new WasteRecord(
                wasteId,
                item.getId(),
                updatedItem.getName(),
                ownerUsername,
                wastedQuantity,
                updatedItem.getUnit(),
                reason,
                unitPrice,
                estimatedLoss,
                notes,
                LocalDateTime.now()
        );

        try {
            Document doc = toDocument(record);
            if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                doc.append("idempotencyKey", idempotencyKey.trim());
            }
            wasteCollection.insertOne(doc);
            return record;
        } catch (Exception ex) {
            foodManager.restoreAfterFailedWaste(item.getId(), ownerUsername, wastedQuantity);
            throw new RuntimeException("Failed to save waste record: " + ex.getMessage(), ex);
        }
    }

    public List<WasteRecord> getMyWasteRecords() {
        requireWasteAccess();
        if (UserSession.isAdmin()) {
            return getAllWasteRecords();
        }
        return queryList(Filters.eq("ownerUsername", UserSession.getCurrentUser().getUsername()));
    }

    public List<WasteRecord> getAllWasteRecords() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admins can view all waste records.");
        }
        return queryList(new Document());
    }

    public List<WasteRecord> getWasteRecordsByUser(String username) {
        if (!UserSession.isAdmin()) {
            String current = UserSession.isLoggedIn() ? UserSession.getCurrentUser().getUsername() : "";
            if (!current.equals(username)) {
                throw new SecurityException("Access Denied! You cannot view another user's waste history.");
            }
        }
        if (username == null || username.isBlank() || "All".equalsIgnoreCase(username)) {
            return getAllWasteRecords();
        }
        return queryList(Filters.eq("ownerUsername", username.trim()));
    }

    public int getTotalWastedQuantity(List<WasteRecord> records) {
        return records.stream().mapToInt(WasteRecord::getWastedQuantity).sum();
    }

    public BigDecimal getTotalEstimatedLoss(List<WasteRecord> records) {
        return records.stream()
                .map(WasteRecord::getEstimatedLoss)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<String, Integer> getWasteQuantityByReason(List<WasteRecord> records) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (WasteRecord r : records) {
            String key = r.getWasteReason().getDisplayName();
            counts.put(key, counts.getOrDefault(key, 0) + r.getWastedQuantity());
        }
        return counts;
    }

    private List<WasteRecord> queryList(Bson filter) {
        List<WasteRecord> list = new ArrayList<>();
        for (Document doc : wasteCollection.find(filter).sort(Sorts.descending("recordedAt"))) {
            list.add(mapDocument(doc));
        }
        return list;
    }

    private Document toDocument(WasteRecord r) {
        return new Document()
                .append("wasteId", r.getWasteId())
                .append("foodItemId", r.getFoodItemId())
                .append("foodName", r.getFoodName())
                .append("ownerUsername", r.getOwnerUsername())
                .append("wastedQuantity", r.getWastedQuantity())
                .append("unit", r.getUnit())
                .append("wasteReason", r.getWasteReason().name())
                .append("purchasePrice", r.getPurchasePrice() != null ? r.getPurchasePrice().doubleValue() : 0.0)
                .append("estimatedLoss", r.getEstimatedLoss() != null ? r.getEstimatedLoss().doubleValue() : 0.0)
                .append("notes", r.getNotes())
                .append("recordedAt", r.getRecordedAt() != null ? r.getRecordedAt().toString() : LocalDateTime.now().toString());
    }

    private WasteRecord mapDocument(Document doc) {
        BigDecimal price = doc.get("purchasePrice") instanceof Number n
                ? BigDecimal.valueOf(n.doubleValue()) : BigDecimal.ZERO;
        BigDecimal loss = doc.get("estimatedLoss") instanceof Number n
                ? BigDecimal.valueOf(n.doubleValue()) : BigDecimal.ZERO;
        LocalDateTime recordedAt = LocalDateTime.now();
        try {
            String raw = doc.getString("recordedAt");
            if (raw != null && !raw.isBlank()) {
                recordedAt = LocalDateTime.parse(raw);
            }
        } catch (Exception ignored) {
        }
        int qty = doc.get("wastedQuantity") instanceof Number n ? n.intValue() : 1;
        return new WasteRecord(
                doc.getString("wasteId"),
                doc.getString("foodItemId"),
                doc.getString("foodName"),
                doc.getString("ownerUsername"),
                qty,
                doc.getString("unit"),
                WasteReason.fromString(doc.getString("wasteReason")),
                price,
                loss,
                doc.getString("notes"),
                recordedAt
        );
    }

    public void closeConnection() {
        foodManager.closeConnection();
        connection.closeConnection();
    }
}
