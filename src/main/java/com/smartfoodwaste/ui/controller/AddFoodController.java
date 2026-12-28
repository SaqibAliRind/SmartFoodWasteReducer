package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.time.LocalDate;

public class AddFoodController {

    @FXML private TextField idField;
    @FXML private TextField nameField;
    @FXML private TextField categoryField;
    @FXML private TextField quantityField;
    @FXML private DatePicker expiryPicker;
    @FXML private ComboBox<String> statusCombo;
    @FXML private ComboBox<String> iconCombo;
    @FXML private Label feedbackLabel;

    @FXML
    public void initialize() {
        statusCombo.setItems(FXCollections.observableArrayList("Available", "Used", "Wasted"));
        statusCombo.setValue("Available");
        if (iconCombo != null) {
            iconCombo.setItems(FoodIconHelper.ICON_OPTIONS);
            iconCombo.setValue(FoodIconHelper.ICON_OPTIONS.get(0));
        }
        expiryPicker.setValue(LocalDate.now().plusDays(7));
    }

    @FXML
    private void handleSaveFood() {
        hideFeedback();

        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin users can add food items.");
            return;
        }

        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String category = categoryField.getText().trim();
        String quantityText = quantityField.getText().trim();
        LocalDate expiryDate = expiryPicker.getValue();
        String status = statusCombo.getValue();

        if (id.isEmpty() || name.isEmpty() || category.isEmpty() || quantityText.isEmpty() || expiryDate == null || status == null) {
            showError("Please fill in all required fields.");
            return;
        }

        if (id.contains(" ")) {
            showError("Food ID cannot contain spaces.");
            return;
        }

        if (name.matches(".*\\d.*")) {
            showError("Food name cannot contain numbers.");
            return;
        }

        if (category.matches(".*\\d.*")) {
            showError("Category cannot contain numbers.");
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

        if (expiryDate.isBefore(LocalDate.now())) {
            showError("Expiry date cannot be in the past.");
            return;
        }

        String selectedIcon = iconCombo != null ? FoodIconHelper.extractIconEmoji(iconCombo.getValue()) : null;
        FoodItem food = new FoodItem(id, name, category, quantity, expiryDate.toString(), status, selectedIcon);
        FoodManager manager = null;

        try {
            manager = new FoodManager();
            manager.addFood(food);
            AlertHelper.showInfo("Food Added", "Food item \"" + name + "\" added successfully!");
            handleClear();
            showSuccess("Saved \"" + name + "\" (ID: " + id + ") to MongoDB.");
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
        idField.clear();
        nameField.clear();
        categoryField.clear();
        quantityField.clear();
        expiryPicker.setValue(LocalDate.now().plusDays(7));
        statusCombo.setValue("Available");
        if (iconCombo != null) {
            iconCombo.setValue(FoodIconHelper.ICON_OPTIONS.get(0));
        }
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
