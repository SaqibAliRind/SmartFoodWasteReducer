package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class SuggestionFrame extends JFrame {

    public SuggestionFrame() {

        setTitle("Smart Food Suggestions");
        setSize(650, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JTextArea suggestionArea = new JTextArea();
        suggestionArea.setFont(new Font("Arial", Font.PLAIN, 16));
        suggestionArea.setEditable(false);
        suggestionArea.setMargin(new Insets(15, 15, 15, 15));

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                StringBuilder suggestions = new StringBuilder();

                suggestions.append("===== SMART FOOD SUGGESTIONS =====\n\n");

                for (FoodItem food : foodList) {

                    LocalDate today = LocalDate.now();
                    LocalDate expiry = LocalDate.parse(food.getExpiryDate());

                    long daysLeft = ChronoUnit.DAYS.between(today, expiry);

                    suggestions.append("Food: ")
                            .append(food.getName())
                            .append("\n");

                    if (food.getStatus().equalsIgnoreCase("Wasted")) {

                        suggestions.append("Already marked as wasted.\n");

                    } else if (food.getStatus().equalsIgnoreCase("Used")) {

                        suggestions.append("This food has already been used.\n");

                    } else if (daysLeft < 0) {

                        suggestions.append("Suggestion: Do not consume expired food.\n");

                    } else if (daysLeft == 0) {

                        suggestions.append("Suggestion: Use this food today.\n");

                    } else if (daysLeft <= 3) {

                        suggestions.append("Suggestion: Use this food soon!\n");

                        if (food.getName().equalsIgnoreCase("Milk")) {
                            suggestions.append("Recipe Idea: Milkshake or Tea.\n");
                        } else if (food.getName().equalsIgnoreCase("Bread")) {
                            suggestions.append("Recipe Idea: Sandwich or Bread Toast.\n");
                        } else if (food.getName().equalsIgnoreCase("Vegetables")) {
                            suggestions.append("Recipe Idea: Vegetable Soup.\n");
                        }

                    } else {

                        suggestions.append("Suggestion: Food is safe to use normally.\n");
                    }

                    suggestions.append("\n-----------------------------\n\n");
                }

                if (foodList.isEmpty()) {
                    suggestions.append("No food items available.");
                }

                suggestionArea.setText(suggestions.toString());

            } finally {
                manager.closeConnection();
            }

        } catch (Exception e) {
            suggestionArea.setText("Error: " + e.getMessage());
        }

        add(new JScrollPane(suggestionArea), BorderLayout.CENTER);

        setVisible(true);
    }
}