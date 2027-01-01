package com.smartfoodwaste.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a structured recipe stored in MongoDB or seeded in the catalogue.
 */
public class Recipe {

    private String recipeId;
    private String recipeName;
    private String description;
    private String category;
    private List<RecipeIngredient> ingredients;
    private List<String> instructions;
    private int preparationTime;
    private int cookingTime;
    private int servings;
    private String difficulty;
    private Instant createdAt;

    public Recipe() {
        this.ingredients = new ArrayList<>();
        this.instructions = new ArrayList<>();
        this.servings = 2;
        this.difficulty = "Easy";
        this.createdAt = Instant.now();
    }

    public Recipe(String recipeId, String recipeName, String description, String category,
                  List<RecipeIngredient> ingredients, List<String> instructions,
                  int preparationTime, int cookingTime, int servings, String difficulty, Instant createdAt) {
        this.recipeId = recipeId;
        this.recipeName = recipeName;
        this.description = description;
        this.category = category;
        this.ingredients = ingredients != null ? new ArrayList<>(ingredients) : new ArrayList<>();
        this.instructions = instructions != null ? new ArrayList<>(instructions) : new ArrayList<>();
        this.preparationTime = Math.max(0, preparationTime);
        this.cookingTime = Math.max(0, cookingTime);
        this.servings = Math.max(1, servings);
        this.difficulty = (difficulty != null && !difficulty.isBlank()) ? difficulty : "Easy";
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getRecipeId() { return recipeId; }
    public void setRecipeId(String recipeId) { this.recipeId = recipeId; }

    public String getRecipeName() { return recipeName; }
    public void setRecipeName(String recipeName) { this.recipeName = recipeName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public List<RecipeIngredient> getIngredients() { return ingredients; }
    public void setIngredients(List<RecipeIngredient> ingredients) {
        this.ingredients = ingredients != null ? new ArrayList<>(ingredients) : new ArrayList<>();
    }

    public List<String> getInstructions() { return instructions; }
    public void setInstructions(List<String> instructions) {
        this.instructions = instructions != null ? new ArrayList<>(instructions) : new ArrayList<>();
    }

    public int getPreparationTime() { return preparationTime; }
    public void setPreparationTime(int preparationTime) { this.preparationTime = Math.max(0, preparationTime); }

    public int getCookingTime() { return cookingTime; }
    public void setCookingTime(int cookingTime) { this.cookingTime = Math.max(0, cookingTime); }

    public int getServings() { return servings; }
    public void setServings(int servings) { this.servings = Math.max(1, servings); }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
