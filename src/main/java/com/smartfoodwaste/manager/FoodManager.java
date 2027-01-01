package com.smartfoodwaste.manager;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.FoodCondition;
import com.smartfoodwaste.model.FoodItem;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FoodManager {

    private final MongoDBConnection connection;
    private final MongoCollection<Document> foodCollection;
    private final MongoCollection<Document> counterCollection;

    public FoodManager() {
        connection = new MongoDBConnection();
        MongoDatabase database = connection.getDatabase();
        foodCollection = database.getCollection("FoodItems");
        counterCollection = database.getCollection("counters");
    }

    private void requireInventoryAccess() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isFoodDonor()) {
            throw new SecurityException("Access Denied! Food Donors do not have access to Food Inventory.");
        }
    }

    private void requireAdmin() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admin can perform this operation.");
        }
    }

    /**
     * Generates a unique human-readable ID (e.g. FOOD-0001) using an atomic MongoDB counter.
     */
    public String generateNextFoodId() {
        Document updated = counterCollection.findOneAndUpdate(
                Filters.eq("_id", "food_id"),
                Updates.inc("seq", 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
        long seq = updated != null && updated.get("seq") != null ? ((Number) updated.get("seq")).longValue() : 1L;
        String candidate = String.format("FOOD-%04d", seq);
        while (foodCollection.countDocuments(idFilter(candidate)) > 0) {
            updated = counterCollection.findOneAndUpdate(
                    Filters.eq("_id", "food_id"),
                    Updates.inc("seq", 1L),
                    new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
            );
            seq = updated != null && updated.get("seq") != null ? ((Number) updated.get("seq")).longValue() : seq + 1;
            candidate = String.format("FOOD-%04d", seq);
        }
        return candidate;
    }

    public void addFood(FoodItem food) {
        requireInventoryAccess();
        validateFood(food);

        String foodId = food.getId();
        if (foodId == null || foodId.isBlank()) {
            foodId = generateNextFoodId();
            food.setId(foodId);
        } else if (foodCollection.countDocuments(idFilter(foodId)) > 0) {
            throw new IllegalArgumentException("Food ID already exists!");
        }

        // Enforce server-side ownership from authenticated session
        String authenticatedUser = UserSession.getCurrentUser().getUsername();
        String owner = UserSession.isAdmin() && food.getOwnerUsername() != null && !food.getOwnerUsername().isBlank()
                ? food.getOwnerUsername().trim()
                : authenticatedUser;
        food.setOwnerUsername(owner);

        Instant now = Instant.now();
        food.setCreatedAt(now);
        food.setUpdatedAt(now);

        Document document = new Document()
                .append("id", foodId)
                .append("foodId", foodId)
                .append("name", food.getName().trim())
                .append("category", food.getCategory().trim())
                .append("quantity", food.getQuantity())
                .append("reservedQuantity", food.getReservedQuantity())
                .append("unit", food.getUnit())
                .append("purchaseDate", food.getPurchaseDate() != null ? food.getPurchaseDate().toString() : LocalDate.now().toString())
                .append("expiryDate", food.getExpiryDate())
                .append("storageLocation", food.getStorageLocation())
                .append("foodCondition", food.getFoodCondition().getDisplayName())
                .append("purchasePrice", food.getPurchasePrice() != null ? food.getPurchasePrice().doubleValue() : 0.0)
                .append("notes", food.getNotes() != null ? food.getNotes().trim() : "")
                .append("ownerUsername", owner)
                .append("createdAt", now.toString())
                .append("updatedAt", now.toString())
                .append("status", food.getStatus() != null ? food.getStatus() : "Available");

        if (food.getIcon() != null && !food.getIcon().isBlank()) {
            document.append("icon", food.getIcon());
        }

        foodCollection.insertOne(document);
    }

    /**
     * Returns global inventory for ADMIN; returns only owned records for REGULAR_USER.
     * Legacy records without ownerUsername are visible only to ADMIN.
     */
    public List<FoodItem> getAllFood() {
        requireInventoryAccess();
        List<FoodItem> foodList = new ArrayList<>();

        Bson query = UserSession.isAdmin()
                ? new Document()
                : Filters.eq("ownerUsername", UserSession.getCurrentUser().getUsername());

        for (Document document : foodCollection.find(query)) {
            foodList.add(mapDocument(document));
        }
        return foodList;
    }

    public void updateFood(String id, int newQuantity) {
        requireInventoryAccess();
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }

        Bson filter = buildAuthorizedIdFilter(id);
        var result = foodCollection.updateOne(
                filter,
                Updates.combine(
                        Updates.set("quantity", newQuantity),
                        Updates.set("updatedAt", Instant.now().toString())
                )
        );
        if (result.getMatchedCount() == 0) {
            throw new SecurityException("Food item not found or you do not have permission to update it.");
        }
    }

    public void updateFoodItem(FoodItem food) {
        requireInventoryAccess();
        validateFood(food);

        Bson filter = buildAuthorizedIdFilter(food.getId());
        var result = foodCollection.updateOne(
                filter,
                Updates.combine(
                        Updates.set("name", food.getName().trim()),
                        Updates.set("category", food.getCategory().trim()),
                        Updates.set("quantity", food.getQuantity()),
                        Updates.set("unit", food.getUnit()),
                        Updates.set("purchaseDate", food.getPurchaseDate() != null ? food.getPurchaseDate().toString() : LocalDate.now().toString()),
                        Updates.set("expiryDate", food.getExpiryDate()),
                        Updates.set("storageLocation", food.getStorageLocation()),
                        Updates.set("foodCondition", food.getFoodCondition().getDisplayName()),
                        Updates.set("purchasePrice", food.getPurchasePrice() != null ? food.getPurchasePrice().doubleValue() : 0.0),
                        Updates.set("notes", food.getNotes() != null ? food.getNotes().trim() : ""),
                        Updates.set("status", food.getStatus()),
                        Updates.set("icon", food.getIcon()),
                        Updates.set("updatedAt", Instant.now().toString())
                )
        );

        if (result.getMatchedCount() == 0) {
            throw new SecurityException("Food item not found or you do not have permission to update it.");
        }
    }

    public void deleteFood(String id) {
        requireInventoryAccess();
        Bson filter = buildAuthorizedIdFilter(id);
        var result = foodCollection.deleteOne(filter);
        if (result.getDeletedCount() == 0) {
            throw new SecurityException("Food item not found or you do not have permission to delete it.");
        }
    }

    /**
     * Admin-only controlled assignment of legacy unassigned food items.
     */
    public void assignOwnerByAdmin(String foodId, String targetUsername) {
        requireAdmin();
        if (targetUsername == null || targetUsername.isBlank()) {
            throw new IllegalArgumentException("Target username is required.");
        }
        var result = foodCollection.updateOne(
                idFilter(foodId),
                Updates.combine(
                        Updates.set("ownerUsername", targetUsername.trim()),
                        Updates.set("updatedAt", Instant.now().toString())
                )
        );
        if (result.getMatchedCount() == 0) {
            throw new IllegalArgumentException("Food ID not found: " + foodId);
        }
    }

    private Bson buildAuthorizedIdFilter(String id) {
        Bson idMatch = idFilter(id);
        if (UserSession.isAdmin()) {
            return idMatch;
        }
        return Filters.and(idMatch, Filters.eq("ownerUsername", UserSession.getCurrentUser().getUsername()));
    }

    private Bson idFilter(String id) {
        return Filters.or(Filters.eq("foodId", id), Filters.eq("id", id));
    }

    public static void validateFood(FoodItem food) {
        if (food == null) {
            throw new IllegalArgumentException("Food item cannot be null.");
        }
        if (food.getName() == null || food.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Food name is required.");
        }
        if (food.getCategory() == null || food.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Food category is required.");
        }
        if (food.getQuantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if (food.getPurchasePrice() != null && food.getPurchasePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Purchase price cannot be negative.");
        }
        LocalDate expiry;
        try {
            expiry = LocalDate.parse(food.getExpiryDate());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Expiry date must be a valid date (YYYY-MM-DD).");
        }
        if (food.getPurchaseDate() != null && food.getPurchaseDate().isAfter(expiry)) {
            throw new IllegalArgumentException("Purchase date cannot be after expiry date.");
        }
    }

    private FoodItem mapDocument(Document doc) {
        String mongoId = doc.getObjectId("_id") != null ? doc.getObjectId("_id").toHexString() : null;
        String foodId = doc.getString("foodId");
        if (foodId == null || foodId.isBlank()) {
            foodId = doc.getString("id");
        }
        int qty = doc.get("quantity") instanceof Number n ? n.intValue() : 1;
        int reservedQty = doc.get("reservedQuantity") instanceof Number n ? Math.max(0, n.intValue()) : 0;

        BigDecimal price = BigDecimal.ZERO;
        Object rawPrice = doc.get("purchasePrice");
        if (rawPrice instanceof Number n) {
            price = BigDecimal.valueOf(n.doubleValue());
        }

        LocalDate purchaseDate = parseDate(doc.getString("purchaseDate"), LocalDate.now());
        Instant createdAt = parseInstant(doc.getString("createdAt"));
        Instant updatedAt = parseInstant(doc.getString("updatedAt"));

        FoodItem item = new FoodItem(
                mongoId,
                foodId,
                doc.getString("name"),
                doc.getString("category"),
                qty,
                doc.getString("unit"),
                purchaseDate,
                doc.getString("expiryDate"),
                doc.getString("storageLocation"),
                FoodCondition.fromString(doc.getString("foodCondition")),
                price,
                doc.getString("notes"),
                doc.getString("ownerUsername"),
                createdAt,
                updatedAt,
                doc.getString("status"),
                doc.getString("icon")
        );
        item.setReservedQuantity(reservedQty);
        return item;
    }

    /**
     * Returns food items owned by a Food Donor (or all for Admin) that have unreserved quantity > 0.
     */
    public List<FoodItem> getOwnedFoodForDonor(String donorUsername) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        String current = UserSession.getCurrentUser().getUsername();
        if (!UserSession.isAdmin() && (!UserSession.isFoodDonor() || !current.equals(donorUsername))) {
            throw new SecurityException("Access Denied! You can only view your own surplus food items.");
        }
        List<FoodItem> list = new ArrayList<>();
        for (Document doc : foodCollection.find(Filters.eq("ownerUsername", donorUsername))) {
            FoodItem item = mapDocument(doc);
            if (item.getUnreservedQuantity() > 0) {
                list.add(item);
            }
        }
        return list;
    }

    /**
     * Allows a Food Donor (or Admin) to register a surplus food item under their own username for donation.
     */
    public FoodItem addDonorSurplusFood(FoodItem food) {
        if (!UserSession.isLoggedIn() || (!UserSession.isFoodDonor() && !UserSession.isAdmin())) {
            throw new SecurityException("Access Denied! Only Food Donors or Admins can register surplus food.");
        }
        validateFood(food);
        String foodId = food.getId();
        if (foodId == null || foodId.isBlank()) {
            foodId = generateNextFoodId();
            food.setId(foodId);
        } else if (foodCollection.countDocuments(idFilter(foodId)) > 0) {
            throw new IllegalArgumentException("Food ID already exists!");
        }
        String owner = UserSession.getCurrentUser().getUsername();
        food.setOwnerUsername(owner);
        Instant now = Instant.now();
        food.setCreatedAt(now);
        food.setUpdatedAt(now);

        Document document = new Document()
                .append("id", foodId)
                .append("foodId", foodId)
                .append("name", food.getName().trim())
                .append("category", food.getCategory().trim())
                .append("quantity", food.getQuantity())
                .append("reservedQuantity", 0)
                .append("unit", food.getUnit())
                .append("purchaseDate", food.getPurchaseDate() != null ? food.getPurchaseDate().toString() : LocalDate.now().toString())
                .append("expiryDate", food.getExpiryDate())
                .append("storageLocation", food.getStorageLocation())
                .append("foodCondition", food.getFoodCondition().getDisplayName())
                .append("purchasePrice", food.getPurchasePrice() != null ? food.getPurchasePrice().doubleValue() : 0.0)
                .append("notes", food.getNotes() != null ? food.getNotes().trim() : "")
                .append("ownerUsername", owner)
                .append("createdAt", now.toString())
                .append("updatedAt", now.toString())
                .append("status", food.getStatus() != null ? food.getStatus() : "Available");
        if (food.getIcon() != null && !food.getIcon().isBlank()) {
            document.append("icon", food.getIcon());
        }
        foodCollection.insertOne(document);
        return food;
    }

    /**
     * Fetches a single food item by foodId/id without bypassing caller authorization.
     */
    public FoodItem findByIdInternal(String foodId) {
        Document doc = foodCollection.find(idFilter(foodId)).first();
        return doc != null ? mapDocument(doc) : null;
    }

    /**
     * Atomically reserves unreserved inventory for a donation listing.
     */
    public FoodItem reserveForDonation(String foodId, String ownerUsername, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Donation quantity must be greater than zero.");
        }
        Bson unreservedCheck = new Document("$expr", new Document("$gte", List.of(
                new Document("$subtract", List.of("$quantity", new Document("$ifNull", List.of("$reservedQuantity", 0)))),
                qty
        )));
        Bson filter = Filters.and(idFilter(foodId), Filters.eq("ownerUsername", ownerUsername), unreservedCheck);
        Document updated = foodCollection.findOneAndUpdate(
                filter,
                Updates.combine(
                        Updates.inc("reservedQuantity", qty),
                        Updates.set("updatedAt", Instant.now().toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            throw new IllegalStateException("Insufficient unreserved quantity or food item not owned by donor.");
        }
        return mapDocument(updated);
    }

    /**
     * Atomically releases a previously reserved donation quantity.
     */
    public void releaseReservation(String foodId, String ownerUsername, int qty) {
        if (qty <= 0 || foodId == null || ownerUsername == null) {
            return;
        }
        Bson filter = Filters.and(
                idFilter(foodId),
                Filters.eq("ownerUsername", ownerUsername),
                Filters.gte("reservedQuantity", qty)
        );
        foodCollection.updateOne(
                filter,
                Updates.combine(
                        Updates.inc("reservedQuantity", -qty),
                        Updates.set("updatedAt", Instant.now().toString())
                )
        );
    }

    /**
     * Atomically deducts donated quantity from inventory and releases its reservation upon completion.
     */
    public boolean deductCompletedDonation(String foodId, String ownerUsername, int qty) {
        if (qty <= 0 || foodId == null || ownerUsername == null) {
            return false;
        }
        Bson filter = Filters.and(
                idFilter(foodId),
                Filters.eq("ownerUsername", ownerUsername),
                Filters.gte("quantity", qty),
                Filters.gte("reservedQuantity", qty)
        );
        Document updated = foodCollection.findOneAndUpdate(
                filter,
                Updates.combine(
                        Updates.inc("quantity", -qty),
                        Updates.inc("reservedQuantity", -qty),
                        Updates.set("updatedAt", Instant.now().toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            return false;
        }
        int remaining = updated.get("quantity") instanceof Number n ? n.intValue() : 0;
        if (remaining <= 0) {
            foodCollection.updateOne(idFilter(foodId), Updates.set("status", "Donated"));
        }
        return true;
    }

    /**
     * Atomically deducts wasted quantity from unreserved inventory (protecting reserved donations).
     */
    public FoodItem deductForWaste(String foodId, String ownerUsername, int wastedQty) {
        if (wastedQty <= 0) {
            throw new IllegalArgumentException("Wasted quantity must be greater than zero.");
        }
        Bson unreservedCheck = new Document("$expr", new Document("$gte", List.of(
                new Document("$subtract", List.of("$quantity", new Document("$ifNull", List.of("$reservedQuantity", 0)))),
                wastedQty
        )));
        Bson filter = Filters.and(idFilter(foodId), Filters.eq("ownerUsername", ownerUsername), unreservedCheck);
        Document updated = foodCollection.findOneAndUpdate(
                filter,
                Updates.combine(
                        Updates.inc("quantity", -wastedQty),
                        Updates.set("updatedAt", Instant.now().toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            throw new IllegalStateException("Insufficient unreserved quantity or food item does not belong to you.");
        }
        int remaining = updated.get("quantity") instanceof Number n ? n.intValue() : 0;
        if (remaining <= 0) {
            foodCollection.updateOne(idFilter(foodId), Updates.set("status", "Wasted"));
        }
        return mapDocument(updated);
    }

    /**
     * Compensating restore if waste record persistence fails after inventory deduction.
     */
    public void restoreAfterFailedWaste(String foodId, String ownerUsername, int qty) {
        if (qty <= 0 || foodId == null || ownerUsername == null) {
            return;
        }
        foodCollection.updateOne(
                Filters.and(idFilter(foodId), Filters.eq("ownerUsername", ownerUsername)),
                Updates.combine(
                        Updates.inc("quantity", qty),
                        Updates.set("status", "Available"),
                        Updates.set("updatedAt", Instant.now().toString())
                )
        );
    }

    private LocalDate parseDate(String iso, LocalDate fallback) {
        if (iso == null || iso.isBlank()) return fallback;
        try { return LocalDate.parse(iso); } catch (Exception ex) { return fallback; }
    }

    private Instant parseInstant(String iso) {
        if (iso == null || iso.isBlank()) return Instant.now();
        try { return Instant.parse(iso); } catch (Exception ex) { return Instant.now(); }
    }

    public void closeConnection() {
        connection.closeConnection();
    }
}
