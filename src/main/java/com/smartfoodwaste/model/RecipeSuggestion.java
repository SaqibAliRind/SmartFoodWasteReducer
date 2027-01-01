package com.smartfoodwaste.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Scored recipe recommendation generated from a user's current inventory.
 */
public class RecipeSuggestion {

    private final Recipe recipe;
    private final List<String> matchedIngredients;
    private final List<RecipeIngredient> missingIngredients;
    private final double matchPercentage;
    private final double expiryPriorityScore;
    private final double totalScore;
    private final int expiringMatchedCount;
    private final boolean hasUrgentIngredient;
    private final String recommendationReason;

    public RecipeSuggestion(Recipe recipe,
                            List<String> matchedIngredients,
                            List<RecipeIngredient> missingIngredients,
                            double matchPercentage,
                            double expiryPriorityScore,
                            double totalScore,
                            int expiringMatchedCount,
                            boolean hasUrgentIngredient,
                            String recommendationReason) {
        this.recipe = recipe;
        this.matchedIngredients = matchedIngredients != null ? new ArrayList<>(matchedIngredients) : new ArrayList<>();
        this.missingIngredients = missingIngredients != null ? new ArrayList<>(missingIngredients) : new ArrayList<>();
        this.matchPercentage = matchPercentage;
        this.expiryPriorityScore = expiryPriorityScore;
        this.totalScore = totalScore;
        this.expiringMatchedCount = expiringMatchedCount;
        this.hasUrgentIngredient = hasUrgentIngredient;
        this.recommendationReason = recommendationReason;
    }

    public Recipe getRecipe() { return recipe; }
    public List<String> getMatchedIngredients() { return matchedIngredients; }
    public List<RecipeIngredient> getMissingIngredients() { return missingIngredients; }
    public double getMatchPercentage() { return matchPercentage; }
    public double getExpiryPriorityScore() { return expiryPriorityScore; }
    public double getTotalScore() { return totalScore; }
    public int getExpiringMatchedCount() { return expiringMatchedCount; }
    public boolean isHasUrgentIngredient() { return hasUrgentIngredient; }
    public String getRecommendationReason() { return recommendationReason; }
}
