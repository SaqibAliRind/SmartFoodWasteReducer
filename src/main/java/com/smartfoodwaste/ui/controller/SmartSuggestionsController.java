package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class SmartSuggestionsController {

    @FXML
    private VBox suggestionsContainer;

    @FXML
    public void initialize() {
        loadSuggestions();
    }

    @FXML
    public void loadSuggestions() {
        suggestionsContainer.getChildren().clear();

        FoodManager manager = null;
        try {
            manager = new FoodManager();
            List<FoodItem> foodList = manager.getAllFood();

            if (foodList.isEmpty()) {
                VBox emptyCard = new VBox(6);
                emptyCard.getStyleClass().add("card");
                Label emptyLabel = new Label("No food items available to generate suggestions.");
                emptyLabel.getStyleClass().add("page-subtitle");
                emptyCard.getChildren().add(emptyLabel);
                suggestionsContainer.getChildren().add(emptyCard);
                return;
            }

            LocalDate today = LocalDate.now();
            for (FoodItem food : foodList) {
                suggestionsContainer.getChildren().add(buildSuggestionCard(food, today));
            }

        } catch (Exception ex) {
            AlertHelper.showError("Suggestions Error", "Unable to generate suggestions: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private VBox buildSuggestionCard(FoodItem food, LocalDate today) {
        VBox card = new VBox(8);
        card.getStyleClass().add("card");

        LocalDate expiry = LocalDate.parse(food.getExpiryDate());
        long daysLeft = ChronoUnit.DAYS.between(today, expiry);

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label nameLabel = new Label(food.getName() + "  (" + food.getCategory() + " • Qty: " + food.getQuantity() + ")");
        nameLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #164B37;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label();
        String suggestionText;
        String ideaText = null;

        if ("Wasted".equalsIgnoreCase(food.getStatus())) {
            badge.setText("Wasted");
            badge.getStyleClass().add("pill-wasted");
            suggestionText = "Already marked as wasted.";
        } else if ("Used".equalsIgnoreCase(food.getStatus())) {
            badge.setText("Used");
            badge.getStyleClass().add("pill-used");
            suggestionText = "This food has already been used.";
        } else if (daysLeft < 0) {
            badge.setText("Expired");
            badge.getStyleClass().add("pill-expired");
            suggestionText = "Suggestion: Do not consume expired food.";
        } else if (daysLeft == 0) {
            badge.setText("Expires Today");
            badge.getStyleClass().add("pill-soon");
            suggestionText = "Suggestion: Use this food today!";
        } else if (daysLeft <= 3) {
            badge.setText("Use Soon (" + daysLeft + "d left)");
            badge.getStyleClass().add("pill-soon");
            suggestionText = "Suggestion: Use this food soon!";

            if ("Milk".equalsIgnoreCase(food.getName())) {
                ideaText = "Recipe Idea: Milkshake or Tea.";
            } else if ("Bread".equalsIgnoreCase(food.getName())) {
                ideaText = "Recipe Idea: Sandwich or Bread Toast.";
            } else if ("Vegetables".equalsIgnoreCase(food.getName())) {
                ideaText = "Recipe Idea: Vegetable Soup.";
            } else {
                ideaText = "Idea: Include this food in your next meal.";
            }
        } else {
            badge.setText("Safe (" + daysLeft + "d left)");
            badge.getStyleClass().add("pill-safe");
            suggestionText = "Suggestion: Food is safe to use normally.";
        }

        header.getChildren().addAll(nameLabel, spacer, badge);

        Label bodyLabel = new Label(suggestionText);
        bodyLabel.setWrapText(true);
        bodyLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #2E4439;");

        card.getChildren().addAll(header, bodyLabel);

        if (ideaText != null) {
            Label ideaLabel = new Label("🍳 " + ideaText);
            ideaLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #237D50;");
            card.getChildren().add(ideaLabel);
        }

        return card;
    }
}
