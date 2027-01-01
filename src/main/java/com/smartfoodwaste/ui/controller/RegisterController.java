package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.UserFactory;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.Instant;

public class RegisterController {

    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final String PHONE_REGEX = "^[+]?[0-9\\s-]{7,15}$";

    @FXML private VBox registerCard;
    @FXML private TextField fullNameField;
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField visibleConfirmPasswordField;
    @FXML private ComboBox<Role> roleCombo;
    @FXML private CheckBox showPasswordCheck;
    @FXML private Label messageLabel;

    @FXML
    public void initialize() {
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        visibleConfirmPasswordField.textProperty().bindBidirectional(confirmPasswordField.textProperty());

        // Public registration strictly offers only REGULAR_USER and FOOD_DONOR.
        roleCombo.setItems(FXCollections.observableArrayList(Role.publicRegistrationRoles()));
        roleCombo.setValue(Role.REGULAR_USER);

        AnimationHelper.playEntrance(registerCard);
    }

    @FXML
    private void togglePasswordVisibility() {
        boolean show = showPasswordCheck.isSelected();
        visiblePasswordField.setVisible(show);
        visiblePasswordField.setManaged(show);
        passwordField.setVisible(!show);
        passwordField.setManaged(!show);

        visibleConfirmPasswordField.setVisible(show);
        visibleConfirmPasswordField.setManaged(show);
        confirmPasswordField.setVisible(!show);
        confirmPasswordField.setManaged(!show);
    }

    @FXML
    private void handleRegister() {
        hideMessage();

        String fullName = fullNameField.getText().trim();
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        Role selectedRole = roleCombo.getValue();

        if (fullName.isEmpty() || username.isEmpty() || email.isEmpty() || phone.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty() || selectedRole == null) {
            showError("Please fill in all required fields.");
            return;
        }

        if (username.contains(" ")) {
            showError("Username cannot contain spaces.");
            return;
        }

        if (!email.matches(EMAIL_REGEX)) {
            showError("Please enter a valid email address.");
            return;
        }

        if (!phone.matches(PHONE_REGEX)) {
            showError("Please enter a valid phone number (7-15 digits).");
            return;
        }

        if (password.length() < 8) {
            showError("Password must be at least 8 characters long.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showError("Passwords do not match.");
            return;
        }

        if (selectedRole == Role.ADMIN) {
            showError("Administrator accounts cannot be created via public registration.");
            return;
        }

        Instant now = Instant.now();
        User user = UserFactory.create(
                null, fullName, username, email, phone, password,
                selectedRole, AccountStatus.ACTIVE, now, now
        );

        UserManager manager = null;
        try {
            manager = new UserManager();
            manager.registerUser(user);

            AlertHelper.showInfo(
                    "Registration Successful",
                    "Account created for " + fullName + " (" + selectedRole.getDisplayName() + "). You can now sign in."
            );
            handleClear();
            handleBackToLogin();

        } catch (IllegalArgumentException | SecurityException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Registration failed: " + ex.getMessage());
            AlertHelper.showError("Registration Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleClear() {
        fullNameField.clear();
        usernameField.clear();
        emailField.clear();
        phoneField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
        roleCombo.setValue(Role.REGULAR_USER);
        hideMessage();
    }

    @FXML
    private void handleBackToLogin() {
        SceneManager.switchScene(
                "/fxml/login.fxml",
                "Smart Food Waste Reducer - Login",
                980,
                620,
                true
        );
    }

    private void showError(String message) {
        messageLabel.setText(message);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private void hideMessage() {
        messageLabel.setText("");
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
    }
}
