package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.manager.ShoppingListManager;
import com.smartfoodwaste.model.FoodCondition;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.Recipe;
import com.smartfoodwaste.model.RecipeIngredient;
import com.smartfoodwaste.model.RecipeSuggestion;
import com.smartfoodwaste.service.ExpiryChecker;
import com.smartfoodwaste.service.RecipeSuggestionEngine;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.NotificationHelper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class RecipeSuggestionsController implements DashboardChildController {

    @FXML private Label totalIngredientsLabel;
    @FXML private Label recipesFoundLabel;
    @FXML private Label highMatchLabel;
    @FXML private Label nearExpiryLabel;
    @FXML private VBox recipesContainer;

    private DashboardController parentDashboard;
    private List<FoodItem> currentInventory = List.of();

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        loadRecipes();
    }

    @FXML
    public void loadRecipes() {
        recipesContainer.getChildren().clear();

        FoodManager fm = new FoodManager();
        RecipeSuggestionEngine engine = new RecipeSuggestionEngine();
        try {
            currentInventory = UserSession.isFoodDonor()
                    ? fm.getOwnedFoodForDonor(UserSession.getCurrentUser().getUsername())
                    : fm.getAllFood();

            List<FoodItem> eligible = currentInventory.stream()
                    .filter(f -> f.getUnreservedQuantity() > 0
                            && f.getFoodCondition() != FoodCondition.DAMAGED
                            && !ExpiryChecker.isExpired(f)
                            && !"Wasted".equalsIgnoreCase(f.getStatus())
                            && !"Donated".equalsIgnoreCase(f.getStatus()))
                    .toList();

            long nearExpiry = eligible.stream()
                    .filter(f -> ExpiryChecker.isUrgent(f) || ExpiryChecker.isExpiringSoon(f))
                    .count();

            List<RecipeSuggestion> suggestions = engine.getScoredSuggestions();
            long highMatch = suggestions.stream().filter(s -> s.getMatchPercentage() >= 70.0).count();

            totalIngredientsLabel.setText(String.valueOf(eligible.size()));
            recipesFoundLabel.setText(String.valueOf(suggestions.size()));
            highMatchLabel.setText(String.valueOf(highMatch));
            nearExpiryLabel.setText(String.valueOf(nearExpiry));

            if (suggestions.isEmpty()) {
                VBox emptyCard = new VBox(8);
                emptyCard.getStyleClass().add("card-panel");
                Label msg = new Label("No matching recipes found for your eligible inventory.");
                msg.getStyleClass().add("card-title");
                Label sub = new Label("Add fresh or expiring food items (non-expired, non-damaged) to receive tailored recipe recommendations.");
                sub.getStyleClass().add("card-subtitle");
                sub.setWrapText(true);
                emptyCard.getChildren().addAll(msg, sub);
                recipesContainer.getChildren().add(emptyCard);
                return;
            }

            for (RecipeSuggestion s : suggestions) {
                recipesContainer.getChildren().add(buildRecipeCard(s));
            }
            AnimationHelper.playEntrance(recipesContainer);
        } catch (Exception ex) {
            AlertHelper.showError("Recipe Error", "Unable to load recipe suggestions: " + ex.getMessage());
        } finally {
            fm.closeConnection();
            engine.closeConnection();
        }
    }

    private VBox buildRecipeCard(RecipeSuggestion s) {
        Recipe r = s.getRecipe();
        VBox card = new VBox(10);
        card.getStyleClass().add("card-panel");

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(r.getRecipeName());
        title.getStyleClass().add("card-title");

        Label catBadge = new Label(r.getCategory());
        catBadge.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #14532D; -fx-padding: 3 10; -fx-background-radius: 12; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label matchBadge = new Label(String.format("%.0f%% Match", s.getMatchPercentage()));
        String matchColor = s.getMatchPercentage() >= 70 ? "#16A34A; -fx-text-fill: #FFFFFF;" : "#FEF3C7; -fx-text-fill: #92400E;";
        matchBadge.setStyle("-fx-background-color: " + matchColor + " -fx-padding: 3 10; -fx-background-radius: 12; -fx-font-size: 11px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label meta = new Label("Prep: " + r.getPreparationTime() + "m  •  Cook: " + r.getCookingTime() + "m  •  " + r.getDifficulty());
        meta.getStyleClass().add("card-subtitle");

        header.getChildren().addAll(title, catBadge, matchBadge);
        if (s.getExpiringMatchedCount() > 0) {
            Label expBadge = new Label(s.isHasUrgentIngredient() ? "Urgent Expiry Priority" : "Expiring Soon Priority");
            String expColor = s.isHasUrgentIngredient() ? "#FEE2E2; -fx-text-fill: #991B1B;" : "#FFEDD5; -fx-text-fill: #9A3412;";
            expBadge.setStyle("-fx-background-color: " + expColor + " -fx-padding: 3 10; -fx-background-radius: 12; -fx-font-size: 11px; -fx-font-weight: bold;");
            header.getChildren().add(expBadge);
        }
        header.getChildren().addAll(spacer, meta);

        Label reasonLabel = new Label(s.getRecommendationReason());
        reasonLabel.setWrapText(true);
        reasonLabel.getStyleClass().add("body-text");

        String availText = "Available: " + String.join(", ", s.getMatchedIngredients());
        String missingText = s.getMissingIngredients().isEmpty()
                ? "Missing: None — ready to cook!"
                : "Missing: " + s.getMissingIngredients().stream()
                        .map(RecipeIngredient::toString)
                        .collect(Collectors.joining(", "));

        Label availLabel = new Label(availText);
        availLabel.setWrapText(true);
        availLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #16A34A; -fx-font-weight: bold;");

        Label missingLabel = new Label(missingText);
        missingLabel.setWrapText(true);
        missingLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (s.getMissingIngredients().isEmpty() ? "#64748B;" : "#D97706;"));

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);

        Button detailsBtn = new Button("View Recipe Details");
        detailsBtn.getStyleClass().add("btn-secondary");
        detailsBtn.setOnAction(e -> showRecipeDetails(s));
        actions.getChildren().add(detailsBtn);

        if (!UserSession.isFoodDonor() && !s.getMissingIngredients().isEmpty()) {
            Button addMissingBtn = new Button("Add Missing Ingredients to Shopping List");
            addMissingBtn.getStyleClass().add("btn-primary");
            addMissingBtn.setOnAction(e -> handleAddMissingToShoppingList(s));
            actions.getChildren().add(addMissingBtn);
        }

        card.getChildren().addAll(header, reasonLabel, availLabel, missingLabel, actions);
        return card;
    }

    private void showRecipeDetails(RecipeSuggestion s) {
        Recipe r = s.getRecipe();
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(r.getRecipeName() + " — Recipe Details");
        dialog.setHeaderText(r.getRecipeName() + " (" + r.getCategory() + " • " + r.getDifficulty() + ")");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(10);
        content.setPadding(new Insets(12));
        content.setPrefWidth(520);

        Label desc = new Label(r.getDescription() != null ? r.getDescription() : "");
        desc.setWrapText(true);

        Label ingHeader = new Label("Ingredients (Required vs. Your Inventory)");
        ingHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        VBox ingBox = new VBox(4);
        for (RecipeIngredient req : r.getIngredients()) {
            double avail = currentInventory.stream()
                    .filter(f -> f.getName() != null
                            && (f.getName().toLowerCase(Locale.ROOT).contains(req.getIngredientName().toLowerCase(Locale.ROOT))
                            || req.getIngredientName().toLowerCase(Locale.ROOT).contains(f.getName().toLowerCase(Locale.ROOT))))
                    .filter(f -> !ExpiryChecker.isExpired(f) && f.getFoodCondition() != FoodCondition.DAMAGED)
                    .mapToDouble(FoodItem::getUnreservedQuantity)
                    .sum();
            Label line = new Label("• " + req + "  —  In Stock: " + (int) avail);
            ingBox.getChildren().add(line);
        }

        Label stepHeader = new Label("Preparation & Cooking Steps");
        stepHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        VBox stepBox = new VBox(4);
        int idx = 1;
        for (String step : r.getInstructions()) {
            Label l = new Label(idx++ + ". " + step);
            l.setWrapText(true);
            stepBox.getChildren().add(l);
        }

        content.getChildren().addAll(desc, ingHeader, ingBox, stepHeader, stepBox);
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setPrefHeight(360);
        dialog.getDialogPane().setContent(sp);
        dialog.showAndWait();
    }

    private void handleAddMissingToShoppingList(RecipeSuggestion s) {
        ShoppingListManager slm = new ShoppingListManager();
        try {
            int added = slm.addMissingIngredients(s.getRecipe().getRecipeId(), s.getMissingIngredients());
            NotificationHelper.notifyRecipeOrShoppingEvent(
                    "ADD_MISSING|" + s.getRecipe().getRecipeId(),
                    "Shopping List Updated",
                    added + " missing ingredient(s) from " + s.getRecipe().getRecipeName() + " added to your shopping list."
            );
            AlertHelper.showInfo("Shopping List Updated",
                    added + " missing ingredient(s) from " + s.getRecipe().getRecipeName() + " saved to your shopping list.");
            if (parentDashboard != null) {
                parentDashboard.refreshNotifications();
            }
        } catch (Exception ex) {
            AlertHelper.showError("Shopping List Error", ex.getMessage());
        } finally {
            slm.closeConnection();
        }
    }
}
