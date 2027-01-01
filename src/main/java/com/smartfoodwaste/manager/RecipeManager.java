package com.smartfoodwaste.manager;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.Recipe;
import com.smartfoodwaste.model.RecipeIngredient;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the Recipes MongoDB collection and controlled seed catalogue.
 */
public class RecipeManager {

    private final MongoDBConnection connection;
    private final MongoCollection<Document> recipeCollection;

    public RecipeManager() {
        this.connection = new MongoDBConnection();
        MongoDatabase db = connection.getDatabase();
        this.recipeCollection = db.getCollection("Recipes");
    }

    /**
     * Seeds default recipes once using stable recipeIds without duplicating on restart.
     */
    public void seedDefaultRecipesIfAbsent() {
        List<Recipe> defaults = buildDefaultCatalogue();
        for (Recipe r : defaults) {
            if (recipeCollection.countDocuments(Filters.eq("recipeId", r.getRecipeId())) == 0) {
                recipeCollection.insertOne(toDocument(r));
            }
        }
    }

    public List<Recipe> getAllRecipes() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (recipeCollection.countDocuments() == 0) {
            seedDefaultRecipesIfAbsent();
        }
        List<Recipe> list = new ArrayList<>();
        for (Document doc : recipeCollection.find().sort(Sorts.ascending("recipeId"))) {
            list.add(mapDocument(doc));
        }
        return list;
    }

    public Recipe getRecipeById(String recipeId) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        Document doc = recipeCollection.find(Filters.eq("recipeId", recipeId)).first();
        return doc != null ? mapDocument(doc) : null;
    }

    public void addRecipe(Recipe recipe) {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admins can add recipes to the global catalogue.");
        }
        if (recipe == null || recipe.getRecipeName() == null || recipe.getRecipeName().isBlank()) {
            throw new IllegalArgumentException("Recipe name is required.");
        }
        if (recipe.getRecipeId() == null || recipe.getRecipeId().isBlank()) {
            recipe.setRecipeId("REC-" + String.format("%04d", recipeCollection.countDocuments() + 101));
        }
        if (recipeCollection.countDocuments(Filters.eq("recipeId", recipe.getRecipeId())) > 0) {
            throw new IllegalArgumentException("Recipe ID already exists: " + recipe.getRecipeId());
        }
        recipeCollection.insertOne(toDocument(recipe));
    }

    public void deleteRecipe(String recipeId) {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admins can delete recipes.");
        }
        recipeCollection.deleteOne(Filters.eq("recipeId", recipeId));
    }

    public long getTotalRecipeCount() {
        if (recipeCollection.countDocuments() == 0) {
            seedDefaultRecipesIfAbsent();
        }
        return recipeCollection.countDocuments();
    }

    private Document toDocument(Recipe r) {
        List<Document> ingDocs = new ArrayList<>();
        for (RecipeIngredient ing : r.getIngredients()) {
            ingDocs.add(new Document()
                    .append("ingredientName", ing.getIngredientName())
                    .append("requiredQuantity", ing.getRequiredQuantity())
                    .append("unit", ing.getUnit()));
        }
        return new Document()
                .append("recipeId", r.getRecipeId())
                .append("recipeName", r.getRecipeName())
                .append("description", r.getDescription())
                .append("category", r.getCategory())
                .append("ingredients", ingDocs)
                .append("instructions", r.getInstructions())
                .append("preparationTime", r.getPreparationTime())
                .append("cookingTime", r.getCookingTime())
                .append("servings", r.getServings())
                .append("difficulty", r.getDifficulty())
                .append("createdAt", r.getCreatedAt() != null ? r.getCreatedAt().toString() : Instant.now().toString());
    }

    @SuppressWarnings("unchecked")
    private Recipe mapDocument(Document doc) {
        List<RecipeIngredient> ings = new ArrayList<>();
        Object rawIngs = doc.get("ingredients");
        if (rawIngs instanceof List<?> list) {
            for (Object obj : list) {
                if (obj instanceof Document idoc) {
                    double qty = idoc.get("requiredQuantity") instanceof Number n ? n.doubleValue() : 1.0;
                    ings.add(new RecipeIngredient(
                            idoc.getString("ingredientName"),
                            qty,
                            idoc.getString("unit")
                    ));
                }
            }
        }
        List<String> steps = new ArrayList<>();
        Object rawSteps = doc.get("instructions");
        if (rawSteps instanceof List<?> list) {
            for (Object s : list) {
                if (s != null) steps.add(s.toString());
            }
        }
        Instant createdAt = Instant.now();
        try {
            String raw = doc.getString("createdAt");
            if (raw != null && !raw.isBlank()) createdAt = Instant.parse(raw);
        } catch (Exception ignored) {
        }
        int prep = doc.get("preparationTime") instanceof Number n ? n.intValue() : 10;
        int cook = doc.get("cookingTime") instanceof Number n ? n.intValue() : 20;
        int serv = doc.get("servings") instanceof Number n ? n.intValue() : 2;

        return new Recipe(
                doc.getString("recipeId"),
                doc.getString("recipeName"),
                doc.getString("description"),
                doc.getString("category"),
                ings,
                steps,
                prep,
                cook,
                serv,
                doc.getString("difficulty"),
                createdAt
        );
    }

    public static List<Recipe> buildDefaultCatalogue() {
        Instant now = Instant.now();
        return List.of(
                new Recipe("REC-0001", "Vegetable Fried Rice",
                        "Quick aromatic fried rice using leftover or fresh rice and mixed vegetables.",
                        "Grains & Rice",
                        List.of(
                                new RecipeIngredient("Rice", 2, "kg"),
                                new RecipeIngredient("Onion", 1, "Pieces"),
                                new RecipeIngredient("Carrot", 2, "Pieces"),
                                new RecipeIngredient("Egg", 2, "Pieces"),
                                new RecipeIngredient("Cooking Oil", 1, "Bottles")
                        ),
                        List.of("Heat oil in a wok over medium-high heat.",
                                "Saute chopped onions and carrots until tender.",
                                "Push vegetables aside, scramble eggs, then toss with cooked rice."),
                        10, 15, 3, "Easy", now),

                new Recipe("REC-0002", "Chicken Pulao",
                        "Fragrant spiced rice cooked with tender chicken, onions, and tomatoes.",
                        "Main Course",
                        List.of(
                                new RecipeIngredient("Rice", 2, "kg"),
                                new RecipeIngredient("Chicken", 1, "kg"),
                                new RecipeIngredient("Onion", 2, "Pieces"),
                                new RecipeIngredient("Tomato", 2, "Pieces"),
                                new RecipeIngredient("Cooking Oil", 1, "Bottles")
                        ),
                        List.of("Brown sliced onions in oil until golden.",
                                "Add chicken and tomatoes; cook until chicken is seared.",
                                "Add soaked rice and water, cover, and simmer 18 minutes."),
                        15, 25, 4, "Medium", now),

                new Recipe("REC-0003", "Tomato Rice",
                        "Tangy comfort rice dish ideal for using ripe tomatoes quickly.",
                        "Grains & Rice",
                        List.of(
                                new RecipeIngredient("Rice", 1, "kg"),
                                new RecipeIngredient("Tomato", 3, "Pieces"),
                                new RecipeIngredient("Onion", 1, "Pieces"),
                                new RecipeIngredient("Cooking Oil", 1, "Bottles")
                        ),
                        List.of("Saute onions in oil until translucent.",
                                "Add chopped tomatoes and cook into a thick masala.",
                                "Stir in rice and simmer until fluffy."),
                        10, 20, 3, "Easy", now),

                new Recipe("REC-0004", "Potato Curry",
                        "Hearty spiced potato curry with onions and tomatoes.",
                        "Vegetables",
                        List.of(
                                new RecipeIngredient("Potato", 3, "Pieces"),
                                new RecipeIngredient("Tomato", 2, "Pieces"),
                                new RecipeIngredient("Onion", 1, "Pieces"),
                                new RecipeIngredient("Cooking Oil", 1, "Bottles")
                        ),
                        List.of("Fry onions in oil until golden.",
                                "Add diced tomatoes and spices, cook 5 minutes.",
                                "Add cubed potatoes and water; simmer until tender."),
                        10, 20, 3, "Easy", now),

                new Recipe("REC-0005", "Tomato Soup",
                        "Warm velvety soup made from fresh ripe tomatoes.",
                        "Soups",
                        List.of(
                                new RecipeIngredient("Tomato", 4, "Pieces"),
                                new RecipeIngredient("Onion", 1, "Pieces"),
                                new RecipeIngredient("Butter", 1, "Packets")
                        ),
                        List.of("Melt butter and saute chopped onions.",
                                "Add chopped tomatoes and simmer 12 minutes.",
                                "Blend smooth and serve warm."),
                        10, 15, 2, "Easy", now),

                new Recipe("REC-0006", "Bread Sandwich",
                        "Crisp toasted sandwich with fresh vegetables or cheese.",
                        "Bakery & Quick Meals",
                        List.of(
                                new RecipeIngredient("Bread", 1, "Packets"),
                                new RecipeIngredient("Tomato", 1, "Pieces"),
                                new RecipeIngredient("Cheese", 1, "Packets")
                        ),
                        List.of("Layer sliced tomato and cheese between bread slices.",
                                "Toast in a pan or sandwich maker until golden."),
                        5, 5, 2, "Easy", now),

                new Recipe("REC-0007", "Milk Pudding",
                        "Creamy sweet milk pudding to use milk before expiry.",
                        "Desserts & Dairy",
                        List.of(
                                new RecipeIngredient("Milk", 1, "L"),
                                new RecipeIngredient("Sugar", 1, "Packets"),
                                new RecipeIngredient("Rice", 1, "kg")
                        ),
                        List.of("Bring milk to a gentle simmer in a heavy pot.",
                                "Add soaked rice and sugar, stirring frequently until thickened."),
                        5, 25, 4, "Easy", now),

                new Recipe("REC-0008", "Chicken Curry",
                        "Classic home-style chicken curry with rich tomato-onion gravy.",
                        "Main Course",
                        List.of(
                                new RecipeIngredient("Chicken", 1, "kg"),
                                new RecipeIngredient("Onion", 2, "Pieces"),
                                new RecipeIngredient("Tomato", 2, "Pieces"),
                                new RecipeIngredient("Cooking Oil", 1, "Bottles")
                        ),
                        List.of("Saute onions until deep golden.",
                                "Add tomatoes and spices, then sear chicken pieces.",
                                "Simmer covered for 20 minutes until chicken is tender."),
                        15, 25, 4, "Medium", now),

                new Recipe("REC-0009", "Egg Omelette",
                        "Protein-rich fluffy omelette with onions and tomatoes.",
                        "Breakfast",
                        List.of(
                                new RecipeIngredient("Egg", 3, "Pieces"),
                                new RecipeIngredient("Onion", 1, "Pieces"),
                                new RecipeIngredient("Tomato", 1, "Pieces")
                        ),
                        List.of("Whisk eggs with diced onion and tomato.",
                                "Pour into a heated greased skillet and fold when set."),
                        5, 5, 1, "Easy", now),

                new Recipe("REC-0010", "Mixed Vegetable Stir Fry",
                        "Crisp colorful vegetable medley cooked in minutes.",
                        "Vegetables",
                        List.of(
                                new RecipeIngredient("Potato", 2, "Pieces"),
                                new RecipeIngredient("Carrot", 2, "Pieces"),
                                new RecipeIngredient("Onion", 1, "Pieces"),
                                new RecipeIngredient("Tomato", 1, "Pieces")
                        ),
                        List.of("Slice all vegetables evenly.",
                                "Stir-fry over high heat until crisp-tender and serve hot."),
                        10, 12, 2, "Easy", now)
        );
    }

    public void closeConnection() {
        connection.closeConnection();
    }
}
