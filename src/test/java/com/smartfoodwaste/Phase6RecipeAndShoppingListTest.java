package com.smartfoodwaste;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.RecipeManager;
import com.smartfoodwaste.manager.ShoppingListManager;
import com.smartfoodwaste.model.*;
import com.smartfoodwaste.service.RecipeSuggestionEngine;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class Phase6RecipeAndShoppingListTest {

    private static final String PREFIX = "p6test_" + UUID.randomUUID().toString().substring(0, 6);
    private static final String USER_A = PREFIX + "_userA";
    private static final String USER_B = PREFIX + "_userB";
    private static final String DONOR_U = PREFIX + "_donor";
    private static final String ADMIN_U = PREFIX + "_admin";

    private static RecipeSuggestionEngine engine;
    private static ShoppingListManager shoppingManager;

    @BeforeAll
    static void setup() {
        engine = new RecipeSuggestionEngine();
        shoppingManager = new ShoppingListManager();
    }

    @AfterAll
    static void cleanup() {
        MongoDBConnection conn = new MongoDBConnection();
        try {
            MongoDatabase db = conn.getDatabase();
            db.getCollection("ShoppingLists").deleteMany(Filters.regex("ownerUsername", "^" + PREFIX));
        } finally {
            conn.closeConnection();
            engine.closeConnection();
            shoppingManager.closeConnection();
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

    private FoodItem food(String name, int qty, LocalDate expiry, FoodCondition cond) {
        return new FoodItem(
                null, "F-" + name, name, "Other", qty, "Pieces",
                LocalDate.now(), expiry.toString(), "Pantry", cond,
                BigDecimal.ONE, "", USER_A, null, null, "Available", null
        );
    }

    @Test
    @Order(1)
    void testRecipeMatchingScoringExclusionsAndRanking() {
        List<Recipe> catalogue = RecipeManager.buildDefaultCatalogue();
        assertTrue(catalogue.size() >= 10);

        // Empty inventory -> no suggestions
        assertTrue(engine.suggestRecipes(catalogue, List.of()).isEmpty());

        // Expired and Damaged items must be excluded
        List<FoodItem> badOnly = List.of(
                food("Tomato", 5, LocalDate.now().minusDays(2), FoodCondition.FRESH),
                food("Bread", 2, LocalDate.now().plusDays(3), FoodCondition.DAMAGED)
        );
        assertTrue(engine.suggestRecipes(catalogue, badOnly).isEmpty());

        // Tomato Soup (Tomato 4, Onion 1, Butter 1) vs Egg Omelette (Egg 3 urgent, Onion 1, Tomato 1)
        // Give Egg (URGENT, qty 3), Onion (FRESH, qty 2), Tomato (FRESH, qty 2 -> insufficient for Tomato Soup's 4)
        List<FoodItem> inventory = List.of(
                food("Egg", 3, LocalDate.now().plusDays(1), FoodCondition.NEAR_EXPIRY),
                food("Onion", 2, LocalDate.now().plusDays(12), FoodCondition.FRESH),
                food("Tomato", 2, LocalDate.now().plusDays(10), FoodCondition.FRESH)
        );

        List<RecipeSuggestion> suggestions = engine.suggestRecipes(catalogue, inventory);
        assertFalse(suggestions.isEmpty());

        // Egg Omelette has 100% match (3/3) AND urgent expiry -> must rank #1
        RecipeSuggestion top = suggestions.get(0);
        assertEquals("Egg Omelette", top.getRecipe().getRecipeName());
        assertEquals(100.0, top.getMatchPercentage());
        assertTrue(top.getMissingIngredients().isEmpty());
        assertTrue(top.isHasUrgentIngredient());

        // Tomato Soup requires 4 Tomatoes; user only has 2 -> Tomato must appear in missingIngredients with deficit 2
        RecipeSuggestion soup = suggestions.stream()
                .filter(s -> "Tomato Soup".equals(s.getRecipe().getRecipeName()))
                .findFirst()
                .orElseThrow();
        assertTrue(soup.getMissingIngredients().stream()
                .anyMatch(m -> "Tomato".equalsIgnoreCase(m.getIngredientName()) && m.getRequiredQuantity() == 2.0));
        assertTrue(soup.getMissingIngredients().stream()
                .anyMatch(m -> "Butter".equalsIgnoreCase(m.getIngredientName())));
    }

    @Test
    @Order(2)
    void testShoppingListCrudPersistenceAndSecurity() {
        // 1. Create shopping list & add manual item as USER_A
        loginAs(Role.REGULAR_USER, USER_A);
        ShoppingList list = shoppingManager.getOrCreateMyShoppingList();
        assertNotNull(list.getListId());
        assertEquals(USER_A, list.getOwnerUsername());

        list = shoppingManager.addManualItem("Tomato", 2, "Pieces");
        assertEquals(1, list.getItems().size());

        // 2. Duplicate prevention: adding Tomato again merges quantity (2 + 3 = 5)
        list = shoppingManager.addManualItem("tomato", 3, "Pieces");
        assertEquals(1, list.getItems().size());
        assertEquals(5.0, list.getItems().get(0).getQuantity());

        // 3. Add missing recipe ingredients
        int added = shoppingManager.addMissingIngredients("REC-0005", List.of(
                new RecipeIngredient("Tomato", 1, "Pieces"),
                new RecipeIngredient("Butter", 1, "Packets")
        ));
        assertEquals(2, added);

        // 4. Reload from fresh manager to verify MongoDB persistence
        ShoppingListManager freshManager = new ShoppingListManager();
        try {
            ShoppingList reloaded = freshManager.getOrCreateMyShoppingList();
            assertEquals(2, reloaded.getItems().size());
            ShoppingListItem butter = reloaded.getItems().stream()
                    .filter(i -> "Butter".equals(i.getIngredientName()))
                    .findFirst()
                    .orElseThrow();
            assertEquals("REC-0005", butter.getSourceRecipeId());

            // 5. Update quantity & unit
            reloaded = freshManager.updateItemQuantityAndUnit(butter.getItemId(), 2.0, "Boxes");
            ShoppingListItem updatedButter = reloaded.getItems().stream()
                    .filter(i -> i.getItemId().equals(butter.getItemId()))
                    .findFirst().orElseThrow();
            assertEquals(2.0, updatedButter.getQuantity());
            assertEquals("Boxes", updatedButter.getUnit());

            // 6. Mark item purchased & clear purchased
            reloaded = freshManager.markItemPurchased(butter.getItemId(), true);
            assertTrue(reloaded.getItems().stream()
                    .filter(i -> i.getItemId().equals(butter.getItemId()))
                    .findFirst().orElseThrow().isPurchased());

            reloaded = freshManager.clearPurchasedItems();
            assertEquals(1, reloaded.getItems().size());

            // 7. Remove remaining item
            String tomatoId = reloaded.getItems().get(0).getItemId();
            reloaded = freshManager.removeItem(tomatoId);
            assertTrue(reloaded.getItems().isEmpty());
        } finally {
            freshManager.closeConnection();
        }

        // 8. Security: Regular User B cannot access USER_A's shopping list
        loginAs(Role.REGULAR_USER, USER_B);
        assertThrows(SecurityException.class, () -> shoppingManager.getShoppingListForOwner(USER_A));

        // 9. Security: Food Donor cannot access personal shopping list
        loginAs(Role.FOOD_DONOR, DONOR_U);
        assertThrows(SecurityException.class, () -> shoppingManager.getOrCreateMyShoppingList());

        // 10. Security: Admin cannot access/modify USER_A's personal list via getShoppingListForOwner
        loginAs(Role.ADMIN, ADMIN_U);
        assertThrows(SecurityException.class, () -> shoppingManager.getShoppingListForOwner(USER_A));
    }
}
