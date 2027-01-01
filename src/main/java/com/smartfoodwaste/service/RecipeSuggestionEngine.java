package com.smartfoodwaste.service;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.manager.RecipeManager;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodCondition;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.Recipe;
import com.smartfoodwaste.model.RecipeIngredient;
import com.smartfoodwaste.model.RecipeSuggestion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Rule-based smart recipe recommendation engine combining ingredient matching,
 * quantity sufficiency, expiry urgency, and food condition.
 */
public class RecipeSuggestionEngine {

    private final FoodManager foodManager;

    public RecipeSuggestionEngine() {
        this.foodManager = new FoodManager();
    }

    /**
     * Generates scored recipe recommendations for the currently logged-in user's eligible inventory.
     */
    public List<RecipeSuggestion> getScoredSuggestions() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        List<FoodItem> inventory;
        if (UserSession.isFoodDonor()) {
            inventory = foodManager.getOwnedFoodForDonor(UserSession.getCurrentUser().getUsername());
        } else {
            inventory = foodManager.getAllFood();
        }
        RecipeManager recipeManager = new RecipeManager();
        try {
            List<Recipe> catalogue = recipeManager.getAllRecipes();
            return suggestRecipes(catalogue, inventory);
        } finally {
            recipeManager.closeConnection();
        }
    }

    /**
     * Pure scoring algorithm: evaluates a recipe catalogue against a list of inventory items.
     */
    public List<RecipeSuggestion> suggestRecipes(List<Recipe> catalogue, List<FoodItem> inventory) {
        if (catalogue == null || catalogue.isEmpty() || inventory == null || inventory.isEmpty()) {
            return List.of();
        }

        // Filter out expired, damaged, depleted, or non-available food items
        List<FoodItem> eligibleInventory = inventory.stream()
                .filter(this::isEligibleForRecipe)
                .toList();

        if (eligibleInventory.isEmpty()) {
            return List.of();
        }

        List<RecipeSuggestion> results = new ArrayList<>();
        for (Recipe recipe : catalogue) {
            if (recipe.getIngredients() == null || recipe.getIngredients().isEmpty()) {
                continue;
            }
            RecipeSuggestion suggestion = scoreRecipe(recipe, eligibleInventory);
            if (suggestion != null) {
                results.add(suggestion);
            }
        }

        results.sort(Comparator.comparingDouble(RecipeSuggestion::getTotalScore)
                .thenComparingDouble(RecipeSuggestion::getMatchPercentage)
                .reversed());
        return results;
    }

    private boolean isEligibleForRecipe(FoodItem item) {
        if (item == null || item.getName() == null || item.getName().isBlank()) {
            return false;
        }
        if (item.getUnreservedQuantity() <= 0) {
            return false;
        }
        if ("Wasted".equalsIgnoreCase(item.getStatus()) || "Donated".equalsIgnoreCase(item.getStatus())) {
            return false;
        }
        if (item.getFoodCondition() == FoodCondition.DAMAGED) {
            return false;
        }
        return !ExpiryChecker.isExpired(item);
    }

    private RecipeSuggestion scoreRecipe(Recipe recipe, List<FoodItem> eligibleInventory) {
        List<RecipeIngredient> required = recipe.getIngredients();
        List<String> matchedNames = new ArrayList<>();
        List<RecipeIngredient> missingList = new ArrayList<>();

        double sufficientScoreSum = 0.0;
        double expiryPriorityRaw = 0.0;
        double conditionScoreSum = 0.0;
        int expiringMatchedCount = 0;
        boolean hasUrgent = false;

        for (RecipeIngredient req : required) {
            List<FoodItem> matchingItems = findMatchingInventoryItems(req.getIngredientName(), eligibleInventory);
            if (matchingItems.isEmpty()) {
                missingList.add(req);
                continue;
            }

            double availableQty = matchingItems.stream().mapToDouble(FoodItem::getUnreservedQuantity).sum();
            double neededQty = req.getRequiredQuantity();

            if (availableQty >= neededQty) {
                matchedNames.add(req.getIngredientName());
                sufficientScoreSum += 1.0;
            } else {
                // Partial quantity: not treated as fully available, add remaining deficit to missing list
                double ratio = availableQty / neededQty;
                sufficientScoreSum += ratio * 0.6;
                matchedNames.add(req.getIngredientName() + " (low qty)");
                missingList.add(new RecipeIngredient(
                        req.getIngredientName(),
                        Math.max(1.0, Math.ceil(neededQty - availableQty)),
                        req.getUnit()
                ));
            }

            // Determine highest expiry urgency among matching items
            ExpiryStatus mostUrgent = ExpiryStatus.FRESH;
            FoodCondition bestCondition = FoodCondition.GOOD;
            for (FoodItem item : matchingItems) {
                ExpiryStatus st = ExpiryChecker.getExpiryStatus(item);
                if (st == ExpiryStatus.URGENT) {
                    mostUrgent = ExpiryStatus.URGENT;
                } else if (st == ExpiryStatus.EXPIRING_SOON && mostUrgent != ExpiryStatus.URGENT) {
                    mostUrgent = ExpiryStatus.EXPIRING_SOON;
                }
                if (item.getFoodCondition() == FoodCondition.FRESH) {
                    bestCondition = FoodCondition.FRESH;
                }
            }

            if (mostUrgent == ExpiryStatus.URGENT) {
                expiryPriorityRaw += 30.0;
                expiringMatchedCount++;
                hasUrgent = true;
            } else if (mostUrgent == ExpiryStatus.EXPIRING_SOON) {
                expiryPriorityRaw += 18.0;
                expiringMatchedCount++;
            } else {
                expiryPriorityRaw += 5.0;
            }

            conditionScoreSum += (bestCondition == FoodCondition.FRESH ? 100.0 : 75.0);
        }

        if (matchedNames.isEmpty()) {
            return null;
        }

        int totalReq = required.size();
        long fullyMatchedCount = matchedNames.stream().filter(n -> !n.endsWith("(low qty)")).count();
        double matchPercentage = Math.round(((double) fullyMatchedCount / totalReq) * 1000.0) / 10.0;
        double quantityAvailabilityPct = (sufficientScoreSum / totalReq) * 100.0;
        double normalizedExpiryScore = Math.min(100.0, (expiryPriorityRaw / (totalReq * 30.0)) * 100.0);
        double avgConditionScore = conditionScoreSum / Math.max(1, matchedNames.size());

        // Weighted total score (0 - 100)
        double totalScore = Math.round((
                (matchPercentage * 0.50)
                        + (quantityAvailabilityPct * 0.20)
                        + (normalizedExpiryScore * 0.25)
                        + (avgConditionScore * 0.05)
        ) * 10.0) / 10.0;

        String reason = buildReason(matchPercentage, fullyMatchedCount, totalReq, expiringMatchedCount, hasUrgent);
        return new RecipeSuggestion(
                recipe,
                matchedNames,
                missingList,
                matchPercentage,
                Math.round(normalizedExpiryScore * 10.0) / 10.0,
                totalScore,
                expiringMatchedCount,
                hasUrgent,
                reason
        );
    }

    private List<FoodItem> findMatchingInventoryItems(String ingredientName, List<FoodItem> inventory) {
        String target = ingredientName.toLowerCase(Locale.ROOT).trim();
        List<FoodItem> matches = new ArrayList<>();
        for (FoodItem item : inventory) {
            String itemName = item.getName().toLowerCase(Locale.ROOT).trim();
            if (itemName.equals(target) || itemName.contains(target) || target.contains(itemName)) {
                matches.add(item);
            }
        }
        return matches;
    }

    private String buildReason(double matchPct, long matchedCount, int totalReq, int expiringCount, boolean hasUrgent) {
        StringBuilder sb = new StringBuilder();
        sb.append("Recommended because ").append((int) Math.round(matchPct))
                .append("% of ingredients are available (").append(matchedCount).append("/").append(totalReq).append(")");
        if (hasUrgent) {
            sb.append(" and ").append(expiringCount).append(" ingredient(s) are urgently expiring soon.");
        } else if (expiringCount > 0) {
            sb.append(" and ").append(expiringCount).append(" ingredient(s) are approaching expiry.");
        } else {
            sb.append(".");
        }
        return sb.toString();
    }

    /**
     * Legacy string-based method preserved for backward compatibility.
     */
    public List<String> getRecipeSuggestions() {
        List<RecipeSuggestion> scored = getScoredSuggestions();
        if (scored.isEmpty()) {
            return List.of("No recipe suggestions available. Add more available food items.");
        }
        List<String> legacy = new ArrayList<>();
        for (RecipeSuggestion s : scored) {
            legacy.add(s.getRecipe().getRecipeName() + " - " + s.getRecommendationReason());
        }
        return legacy;
    }

    public void closeConnection() {
        foodManager.closeConnection();
    }
}
