package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodCondition;
import com.smartfoodwaste.model.FoodConstants;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class AddFoodController {

    @FXML private TextField idField;
    @FXML private TextField nameField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private ComboBox<String> storageCombo;
    @FXML private TextField quantityField;
    @FXML private ComboBox<String> unitCombo;
    @FXML private DatePicker purchasePicker;
    @FXML private DatePicker expiryPicker;
    @FXML private ComboBox<FoodCondition> conditionCombo;
    @FXML private TextField priceField;
    @FXML private ComboBox<String> statusCombo;
    @FXML private ComboBox<String> iconCombo;
    @FXML private TextArea notesArea;
    @FXML private Label feedbackLabel;

    @FXML
    public void initialize() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "You do not have permission to add food inventory.");
            return;
        }

        idField.setText("Auto-generated on save");
        categoryCombo.setItems(FXCollections.observableArrayList(FoodConstants.CATEGORIES));
        categoryCombo.setValue("Vegetables");

        storageCombo.setItems(FXCollections.observableArrayList(FoodConstants.STORAGE_LOCATIONS));
        storageCombo.setValue("Refrigerator");

        unitCombo.setItems(FXCollections.observableArrayList(FoodConstants.UNITS));
        unitCombo.setValue("Kilograms (kg)");

        conditionCombo.setItems(FXCollections.observableArrayList(FoodCondition.values()));
        conditionCombo.setValue(FoodCondition.FRESH);

        statusCombo.setItems(FXCollections.observableArrayList(FoodConstants.STATUSES));
        statusCombo.setValue("Available");

        iconCombo.setItems(FoodIconHelper.ICON_OPTIONS);
        iconCombo.setValue(FoodIconHelper.ICON_OPTIONS.get(0));

        purchasePicker.setValue(LocalDate.now());
        expiryPicker.setValue(LocalDate.now().plusDays(7));
        priceField.setText("0.00");
    }

    @FXML
    private void handleSaveFood() {
        hideFeedback();

        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot add food inventory.");
            return;
        }

        String name = nameField.getText().trim();
        String category = categoryCombo.getValue();
        String storage = storageCombo.getValue();
        String quantityText = quantityField.getText().trim();
        String unit = unitCombo.getValue();
        LocalDate purchaseDate = purchasePicker.getValue();
        LocalDate expiryDate = expiryPicker.getValue();
        FoodCondition condition = conditionCombo.getValue();
        String priceText = priceField.getText().trim();
        String status = statusCombo.getValue();
        String notes = notesArea.getText() != null ? notesArea.getText().trim() : "";

        if (name.isEmpty() || category == null || storage == null || quantityText.isEmpty()
                || unit == null || purchaseDate == null || expiryDate == null || condition == null || status == null) {
            showError("Please fill in all required fields.");
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityText);
            if (quantity <= 0) {
                showError("Quantity must be greater than zero.");
                return;
            }
        } catch (NumberFormatException ex) {
            showError("Please enter a valid whole number for quantity.");
            return;
        }

        BigDecimal price = BigDecimal.ZERO;
        if (!priceText.isEmpty()) {
            try {
                price = new BigDecimal(priceText);
                if (price.compareTo(BigDecimal.ZERO) < 0) {
                    showError("Purchase price cannot be negative.");
                    return;
                }
            } catch (NumberFormatException ex) {
                showError("Please enter a valid numeric purchase price.");
                return;
            }
        }

        if (purchaseDate.isAfter(expiryDate)) {
            showError("Purchase date cannot be after expiry date.");
            return;
        }

        String selectedIcon = FoodIconHelper.extractIconEmoji(iconCombo.getValue());
        String owner = UserSession.getCurrentUser().getUsername();
        Instant now = Instant.now();

        FoodItem food = new FoodItem(
                null, null, name, category, quantity, unit,
                purchaseDate, expiryDate.toString(), storage, condition,
                price, notes, owner, now, now, status, selectedIcon
        );

        FoodManager manager = null;
        try {
            manager = new FoodManager();
            manager.addFood(food);
            AlertHelper.showInfo("Food Added", "Food item \"" + name + "\" saved with ID: " + food.getFoodId());
            handleClear();
            showSuccess("Saved \"" + name + "\" (" + food.getFoodId() + ") to MongoDB.");
        } catch (IllegalArgumentException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Failed to add food: " + ex.getMessage());
            AlertHelper.showError("Database Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleClear() {
        idField.setText("Auto-generated on save");
        nameField.clear();
        categoryCombo.setValue("Vegetables");
        storageCombo.setValue("Refrigerator");
        quantityField.clear();
        unitCombo.setValue("Kilograms (kg)");
        purchasePicker.setValue(LocalDate.now());
        expiryPicker.setValue(LocalDate.now().plusDays(7));
        conditionCombo.setValue(FoodCondition.FRESH);
        priceField.setText("0.00");
        statusCombo.setValue("Available");
        iconCombo.setValue(FoodIconHelper.ICON_OPTIONS.get(0));
        notesArea.clear();
        hideFeedback();
    }

    private void showError(String message) {
        feedbackLabel.getStyleClass().removeAll("error-label", "success-label");
        feedbackLabel.getStyleClass().add("error-label");
        feedbackLabel.setText(message);
        feedbackLabel.setVisible(true);
        feedbackLabel.setManaged(true);
    }

    private void showSuccess(String message) {
        feedbackLabel.getStyleClass().removeAll("error-label", "success-label");
        feedbackLabel.getStyleClass().add("success-label");
        feedbackLabel.setText(message);
        feedbackLabel.setVisible(true);
        feedbackLabel.setManaged(true);
    }

    private void hideFeedback() {
        feedbackLabel.setText("");
        feedbackLabel.setVisible(false);
        feedbackLabel.setManaged(false);
    }
}
