package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.ui.util.AlertHelper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.time.LocalDate;

public class DonationFormController {

    @FXML private TextField donationIdField;
    @FXML private TextField foodNameField;
    @FXML private TextField donorNameField;
    @FXML private TextField donorContactField;
    @FXML private TextField quantityField;
    @FXML private DatePicker donationDatePicker;
    @FXML private ComboBox<String> statusCombo;
    @FXML private Label feedbackLabel;

    @FXML
    public void initialize() {
        statusCombo.setItems(FXCollections.observableArrayList("Pending", "Donated", "Completed"));
        statusCombo.setValue("Pending");
        donationDatePicker.setValue(LocalDate.now());
    }

    @FXML
    private void handleAddDonation() {
        hideFeedback();

        String donationId = donationIdField.getText().trim();
        String foodName = foodNameField.getText().trim();
        String donorName = donorNameField.getText().trim();
        String donorContact = donorContactField.getText().trim();
        String quantityText = quantityField.getText().trim();
        LocalDate donationDate = donationDatePicker.getValue();
        String status = statusCombo.getValue();

        if (donationId.isEmpty() || foodName.isEmpty() || donorName.isEmpty()
                || donorContact.isEmpty() || quantityText.isEmpty() || donationDate == null || status == null) {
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

        Donation donation = new Donation(
                donationId,
                foodName,
                donorName,
                donorContact,
                quantity,
                donationDate.toString(),
                status
        );

        DonationManager manager = null;
        try {
            manager = new DonationManager();
            manager.addDonation(donation);
            AlertHelper.showInfo("Donation Recorded", "Donation \"" + donationId + "\" added successfully!");
            handleClear();
            showSuccess("Donation \"" + donationId + "\" saved to MongoDB.");
        } catch (IllegalArgumentException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Error recording donation: " + ex.getMessage());
            AlertHelper.showError("Donation Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleClear() {
        donationIdField.clear();
        foodNameField.clear();
        donorNameField.clear();
        donorContactField.clear();
        quantityField.clear();
        donationDatePicker.setValue(LocalDate.now());
        statusCombo.setValue("Pending");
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
