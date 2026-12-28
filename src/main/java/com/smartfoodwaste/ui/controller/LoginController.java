package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private CheckBox showPasswordCheck;

    @FXML
    private Label errorLabel;

    @FXML
    private Button loginButton;

    @FXML
    public void initialize() {
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
    }

    @FXML
    private void togglePasswordVisibility() {
        boolean show = showPasswordCheck.isSelected();
        visiblePasswordField.setVisible(show);
        visiblePasswordField.setManaged(show);
        passwordField.setVisible(!show);
        passwordField.setManaged(!show);
    }

    @FXML
    private void handleLogin() {
        hideError();
        String usernameOrEmail = usernameField.getText().trim();
        String password = passwordField.getText();

        if (usernameOrEmail.isEmpty() || password.isEmpty()) {
            showError("Please enter both username/email and password.");
            return;
        }

        UserManager manager = null;
        try {
            manager = new UserManager();
            User user = manager.loginUser(usernameOrEmail, password);

            if (user == null) {
                showError("Invalid username/email or password.");
                return;
            }

            UserSession.setCurrentUser(user);
            AlertHelper.showInfo(
                    "Login Successful",
                    "Welcome " + user.getUsername() + "!\nRole: " + user.getRole()
            );

            // Navigate to Dashboard (placeholder until Phase 4 dashboard.fxml is ready)
            SceneManager.switchScene(
                    "/fxml/dashboard.fxml",
                    "Smart Food Waste Reducer - Dashboard",
                    1220,
                    760,
                    true
            );

        } catch (Exception ex) {
            showError("Login failed: " + ex.getMessage());
            AlertHelper.showError("Login Error", "Unable to sign in: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleOpenRegister() {
        SceneManager.switchScene(
                "/fxml/register.fxml",
                "Smart Food Waste Reducer - Register",
                900,
                640,
                true
        );
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
