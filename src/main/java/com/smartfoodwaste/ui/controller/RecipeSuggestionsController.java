package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.service.RecipeSuggestionEngine;
import com.smartfoodwaste.ui.util.AlertHelper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

public class RecipeSuggestionsController {

    @FXML
    private VBox recipesContainer;

    @FXML
    public void initialize() {
        loadRecipes();
    }

    @FXML
    public void loadRecipes() {
        recipesContainer.getChildren().clear();

        RecipeSuggestionEngine engine = null;
        try {
            engine = new RecipeSuggestionEngine();
            List<String> suggestions = engine.getRecipeSuggestions();

            for (int i = 0; i < suggestions.size(); i++) {
                recipesContainer.getChildren().add(buildRecipeCard(i + 1, suggestions.get(i)));
            }
        } catch (Exception ex) {
            AlertHelper.showError("Recipe Error", "Unable to load recipe suggestions: " + ex.getMessage());
        } finally {
            if (engine != null) {
                engine.closeConnection();
            }
        }
    }

    private VBox buildRecipeCard(int index, String suggestion) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card");

        String[] parts = suggestion.split(" - ", 2);
        String titleText = parts[0];
        String detailText = parts.length > 1 ? parts[1] : "";

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label badge = new Label("Recipe #" + index);
        badge.getStyleClass().add("pill-available");

        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #164B37;");

        header.getChildren().addAll(badge, title);
        card.getChildren().add(header);

        if (!detailText.isEmpty()) {
            Label detail = new Label(detailText);
            detail.setWrapText(true);
            detail.setStyle("-fx-font-size: 13px; -fx-text-fill: #2E4439;");
            card.getChildren().add(detail);
        }

        return card;
    }
}
