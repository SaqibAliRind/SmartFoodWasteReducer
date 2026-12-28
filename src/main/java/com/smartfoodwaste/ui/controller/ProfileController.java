package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.HBox;

public class ProfileController {

    @FXML private HBox avatarContainer;
    @FXML private Label usernameLabel;
    @FXML private Label emailLabel;
    @FXML private Label roleLabel;

    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label feedbackLabel;

    @FXML
    public void initialize() {
        User user = UserSession.getCurrentUser();
        if (user == null) {
            return;
        }
        if (avatarContainer != null) {
            avatarContainer.getChildren().setAll(FoodIconHelper.createUserAvatar(user.getUsername(), 26));
        }
        usernameLabel.setText(user.getUsername());
        emailLabel.setText(user.getEmail());
        boolean admin = UserSession.isAdmin();
        roleLabel.setText(admin ? "ADMIN" : "USER");
        roleLabel.getStyleClass().removeAll("role-badge-admin", "role-badge-user");
        roleLabel.getStyleClass().add(admin ? "role-badge-admin" : "role-badge-user");
    }

    @FXML
    private void handleChangePassword() {
        hideFeedback();
        User user = UserSession.getCurrentUser();
        if (user == null) {
            return;
        }

        String currentPass = currentPasswordField.getText();
        String newPass = newPasswordField.getText();
        String confirmPass = confirmPasswordField.getText();

        if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            showError("Please fill in all password fields.");
            return;
        }
        if (newPass.length() < 8) {
            showError("New password must be at least 8 characters long.");
            return;
        }
        if (!newPass.equals(confirmPass)) {
            showError("New passwords do not match.");
            return;
        }

        UserManager manager = null;
        try {
            manager = new UserManager();
            manager.changePassword(user.getUsername(), currentPass, newPass);
            AlertHelper.showInfo("Password Updated", "Your password has been updated securely.");
            handleClear();
            showSuccess("Password changed successfully.");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Failed to update password: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleClear() {
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
        hideFeedback();
    }

    private void showError(String msg) {
        feedbackLabel.getStyleClass().removeAll("error-label", "success-label");
        feedbackLabel.getStyleClass().add("error-label");
        feedbackLabel.setText(msg);
        feedbackLabel.setVisible(true);
        feedbackLabel.setManaged(true);
    }

    private void showSuccess(String msg) {
        feedbackLabel.getStyleClass().removeAll("error-label", "success-label");
        feedbackLabel.getStyleClass().add("success-label");
        feedbackLabel.setText(msg);
        feedbackLabel.setVisible(true);
        feedbackLabel.setManaged(true);
    }

    private void hideFeedback() {
        feedbackLabel.setText("");
        feedbackLabel.setVisible(false);
        feedbackLabel.setManaged(false);
    }
}
