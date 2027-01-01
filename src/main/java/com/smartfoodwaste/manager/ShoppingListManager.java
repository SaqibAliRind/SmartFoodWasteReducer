package com.smartfoodwaste.manager;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.RecipeIngredient;
import com.smartfoodwaste.model.ShoppingList;
import com.smartfoodwaste.model.ShoppingListItem;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages owner-scoped shopping lists in MongoDB with strict RBAC and deduplication.
 */
public class ShoppingListManager {

    private final MongoDBConnection connection;
    private final MongoCollection<Document> listCollection;
    private final MongoCollection<Document> counterCollection;

    public ShoppingListManager() {
        this.connection = new MongoDBConnection();
        MongoDatabase db = connection.getDatabase();
        this.listCollection = db.getCollection("ShoppingLists");
        this.counterCollection = db.getCollection("counters");
    }

    private String requireShoppingAccess() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isFoodDonor()) {
            throw new SecurityException("Access Denied! Food Donors cannot access personal shopping lists.");
        }
        return UserSession.getCurrentUser().getUsername();
    }

    private String generateNextListId() {
        Document updated = counterCollection.findOneAndUpdate(
                Filters.eq("_id", "shopping_list_id"),
                Updates.inc("seq", 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
        long seq = updated != null && updated.get("seq") != null ? ((Number) updated.get("seq")).longValue() : 1L;
        return String.format("SL-%04d", seq);
    }

    /**
     * Loads the authenticated user's personal shopping list or creates one if absent.
     */
    public ShoppingList getOrCreateMyShoppingList() {
        String owner = requireShoppingAccess();
        Document doc = listCollection.find(Filters.eq("ownerUsername", owner)).first();
        if (doc != null) {
            return mapDocument(doc);
        }
        Instant now = Instant.now();
        ShoppingList created = new ShoppingList(generateNextListId(), owner, new ArrayList<>(), now, now);
        listCollection.insertOne(toDocument(created));
        return created;
    }

    /**
     * Prevents cross-user access: only the list owner may load a list by username.
     */
    public ShoppingList getShoppingListForOwner(String requestedOwner) {
        String authenticated = requireShoppingAccess();
        if (!authenticated.equals(requestedOwner)) {
            throw new SecurityException("Access Denied! You cannot access another user's personal shopping list.");
        }
        return getOrCreateMyShoppingList();
    }

    public ShoppingList addManualItem(String ingredientName, double quantity, String unit) {
        String owner = requireShoppingAccess();
        if (ingredientName == null || ingredientName.isBlank()) {
            throw new IllegalArgumentException("Ingredient name is required.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        ShoppingList list = getOrCreateMyShoppingList();
        addOrMergeItem(list, ingredientName.trim(), quantity, unit, null);
        saveList(owner, list);
        return list;
    }

    /**
     * Adds missing recipe ingredients to the authenticated user's list without duplicating pending entries.
     */
    public int addMissingIngredients(String recipeId, List<RecipeIngredient> missingIngredients) {
        String owner = requireShoppingAccess();
        if (missingIngredients == null || missingIngredients.isEmpty()) {
            return 0;
        }
        ShoppingList list = getOrCreateMyShoppingList();
        int affected = 0;
        for (RecipeIngredient ing : missingIngredients) {
            if (ing == null || ing.getIngredientName() == null || ing.getIngredientName().isBlank()) {
                continue;
            }
            addOrMergeItem(list, ing.getIngredientName().trim(), ing.getRequiredQuantity(), ing.getUnit(), recipeId);
            affected++;
        }
        if (affected > 0) {
            saveList(owner, list);
        }
        return affected;
    }

    private void addOrMergeItem(ShoppingList list, String name, double qty, String unit, String sourceRecipeId) {
        Instant now = Instant.now();
        String normalizedUnit = (unit != null && !unit.isBlank()) ? unit.trim() : "Pieces";

        // Deduplicate against existing unpurchased items; preserve completed purchased items
        for (ShoppingListItem existing : list.getItems()) {
            if (!existing.isPurchased() && existing.getIngredientName().equalsIgnoreCase(name)) {
                existing.setQuantity(existing.getQuantity() + qty);
                if (existing.getUnit() == null || existing.getUnit().isBlank()) {
                    existing.setUnit(normalizedUnit);
                }
                if (sourceRecipeId != null && (existing.getSourceRecipeId() == null || existing.getSourceRecipeId().isBlank())) {
                    existing.setSourceRecipeId(sourceRecipeId);
                }
                existing.setUpdatedAt(now);
                return;
            }
        }

        ShoppingListItem item = new ShoppingListItem(
                "SLI-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                name,
                qty,
                normalizedUnit,
                false,
                sourceRecipeId,
                now,
                now
        );
        list.getItems().add(item);
    }

    public ShoppingList updateItemQuantityAndUnit(String itemId, double newQuantity, String newUnit) {
        String owner = requireShoppingAccess();
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        ShoppingList list = getOrCreateMyShoppingList();
        ShoppingListItem target = findItem(list, itemId);
        target.setQuantity(newQuantity);
        if (newUnit != null && !newUnit.isBlank()) {
            target.setUnit(newUnit.trim());
        }
        target.setUpdatedAt(Instant.now());
        saveList(owner, list);
        return list;
    }

    public ShoppingList markItemPurchased(String itemId, boolean purchased) {
        String owner = requireShoppingAccess();
        ShoppingList list = getOrCreateMyShoppingList();
        ShoppingListItem target = findItem(list, itemId);
        target.setPurchased(purchased);
        target.setUpdatedAt(Instant.now());
        saveList(owner, list);
        return list;
    }

    public ShoppingList removeItem(String itemId) {
        String owner = requireShoppingAccess();
        ShoppingList list = getOrCreateMyShoppingList();
        boolean removed = list.getItems().removeIf(i -> i.getItemId().equals(itemId));
        if (!removed) {
            throw new IllegalArgumentException("Shopping list item not found: " + itemId);
        }
        saveList(owner, list);
        return list;
    }

    public ShoppingList clearPurchasedItems() {
        String owner = requireShoppingAccess();
        ShoppingList list = getOrCreateMyShoppingList();
        list.getItems().removeIf(ShoppingListItem::isPurchased);
        saveList(owner, list);
        return list;
    }

    /**
     * Admin-only global aggregate counts (never exposes personal list contents of other users).
     */
    public long getTotalShoppingListCount() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Admin privileges required for global shopping list statistics.");
        }
        return listCollection.countDocuments();
    }

    public long getTotalShoppingItemCount() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Admin privileges required for global shopping list statistics.");
        }
        long total = 0;
        for (Document doc : listCollection.find()) {
            Object raw = doc.get("items");
            if (raw instanceof List<?> items) {
                total += items.size();
            }
        }
        return total;
    }

    private ShoppingListItem findItem(ShoppingList list, String itemId) {
        return list.getItems().stream()
                .filter(i -> i.getItemId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Shopping list item not found: " + itemId));
    }

    private void saveList(String ownerUsername, ShoppingList list) {
        Instant now = Instant.now();
        list.setUpdatedAt(now);
        Document doc = toDocument(list);
        listCollection.replaceOne(Filters.eq("ownerUsername", ownerUsername), doc);
    }

    private Document toDocument(ShoppingList list) {
        List<Document> itemDocs = new ArrayList<>();
        for (ShoppingListItem item : list.getItems()) {
            itemDocs.add(new Document()
                    .append("itemId", item.getItemId())
                    .append("ingredientName", item.getIngredientName())
                    .append("quantity", item.getQuantity())
                    .append("unit", item.getUnit())
                    .append("purchased", item.isPurchased())
                    .append("sourceRecipeId", item.getSourceRecipeId())
                    .append("addedAt", item.getAddedAt() != null ? item.getAddedAt().toString() : Instant.now().toString())
                    .append("updatedAt", item.getUpdatedAt() != null ? item.getUpdatedAt().toString() : Instant.now().toString()));
        }
        return new Document()
                .append("listId", list.getListId())
                .append("ownerUsername", list.getOwnerUsername())
                .append("items", itemDocs)
                .append("createdAt", list.getCreatedAt() != null ? list.getCreatedAt().toString() : Instant.now().toString())
                .append("updatedAt", list.getUpdatedAt() != null ? list.getUpdatedAt().toString() : Instant.now().toString());
    }

    private ShoppingList mapDocument(Document doc) {
        List<ShoppingListItem> items = new ArrayList<>();
        Object rawItems = doc.get("items");
        if (rawItems instanceof List<?> list) {
            for (Object obj : list) {
                if (obj instanceof Document idoc) {
                    double qty = idoc.get("quantity") instanceof Number n ? n.doubleValue() : 1.0;
                    boolean purchased = Boolean.TRUE.equals(idoc.getBoolean("purchased"));
                    items.add(new ShoppingListItem(
                            idoc.getString("itemId"),
                            idoc.getString("ingredientName"),
                            qty,
                            idoc.getString("unit"),
                            purchased,
                            idoc.getString("sourceRecipeId"),
                            parseInstant(idoc.getString("addedAt")),
                            parseInstant(idoc.getString("updatedAt"))
                    ));
                }
            }
        }
        return new ShoppingList(
                doc.getString("listId"),
                doc.getString("ownerUsername"),
                items,
                parseInstant(doc.getString("createdAt")),
                parseInstant(doc.getString("updatedAt"))
        );
    }

    private Instant parseInstant(String iso) {
        if (iso == null || iso.isBlank()) return Instant.now();
        try { return Instant.parse(iso); } catch (Exception ex) { return Instant.now(); }
    }

    public void closeConnection() {
        connection.closeConnection();
    }
}
