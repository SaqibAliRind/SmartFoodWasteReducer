
package com.smartfoodwaste.service;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;

import java.util.ArrayList;
import java.util.List;

public class RecipeSuggestionEngine {

    private FoodManager foodManager;

    public RecipeSuggestionEngine() {
        foodManager = new FoodManager();
    }

    // Generate Recipe Suggestions
    public List<String> getRecipeSuggestions() {

        List<String> suggestions = new ArrayList<>();

        List<FoodItem> foodList = foodManager.getAllFood();

        for (FoodItem food : foodList) {

            if (!"Available".equalsIgnoreCase(food.getStatus())) {
                continue;
            }

            String name = food.getName().toLowerCase();
            String category = food.getCategory().toLowerCase();

            if (name.contains("rice") || category.contains("rice")) {
                suggestions.add(
                    "Vegetable Fried Rice - Use available rice with vegetables."
                );
            }

            if (name.contains("potato") || category.contains("potato")) {
                suggestions.add(
                    "Potato Curry - Prepare a simple potato curry."
                );
            }

            if (name.contains("tomato") || category.contains("tomato")) {
                suggestions.add(
                    "Tomato Soup - Use tomatoes to prepare fresh soup."
                );
            }

            if (name.contains("bread") || category.contains("bread")) {
                suggestions.add(
                    "Bread Sandwich - Prepare sandwiches using available bread."
                );
            }

            if (name.contains("milk") || category.contains("milk")) {
                suggestions.add(
                    "Milk Pudding - Use available milk to prepare pudding."
                );
            }

            if (name.contains("chicken") || category.contains("chicken")) {
                suggestions.add(
                    "Chicken Curry - Prepare chicken curry with available ingredients."
                );
            }

            if (name.contains("egg") || category.contains("egg")) {
                suggestions.add(
                    "Egg Omelette - Prepare an omelette using available eggs."
                );
            }
        }

        if (suggestions.isEmpty()) {
            suggestions.add(
                "No recipe suggestions available. Add more available food items."
            );
        }

        return suggestions;
    }

    // Close MongoDB Connection
    public void closeConnection() {
        foodManager.closeConnection();
    }
}
