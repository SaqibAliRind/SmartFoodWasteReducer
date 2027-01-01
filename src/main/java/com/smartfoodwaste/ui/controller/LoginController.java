package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Optional;

public class LoginController {

    @FXML
    private VBox heroPanel;

    @FXML
    private StackPane heroBadge;

    @FXML
    private VBox loginCard;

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
        AnimationHelper.playLoginEntrance(heroPanel, loginCard);
        AnimationHelper.playGentleFloat(heroBadge);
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

        } catch (SecurityException ex) {
            showError(ex.getMessage());
            AlertHelper.showWarning("Account Restricted", ex.getMessage());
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
    private void handleForgotPassword() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reset Password");
        dialog.setHeaderText(null);
        if (SceneManager.getPrimaryStage() != null) {
            dialog.initOwner(SceneManager.getPrimaryStage());
        }

        SceneManager.applyStylesheet(dialog.getDialogPane().getScene());
        dialog.getDialogPane().setStyle("-fx-background-color: #FFFFFF; -fx-padding: 12;");
        dialog.getDialogPane().setPrefWidth(420);

        ButtonType resetBtnType = new ButtonType("Reset Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetBtnType, ButtonType.CANCEL);

        Button resetBtn = (Button) dialog.getDialogPane().lookupButton(resetBtnType);
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (resetBtn != null) {
            resetBtn.getStyleClass().add("btn-primary");
        }
        if (cancelBtn != null) {
            cancelBtn.getStyleClass().add("btn-secondary");
        }

        VBox container = new VBox(12);
        container.setPadding(new Insets(12, 14, 6, 14));

        Label heading = new Label("Reset Your Password");
        heading.getStyleClass().add("auth-title");
        heading.setStyle("-fx-font-size: 20px;");

        Label sub = new Label("Verify your registered username and email to set a new password.");
        sub.getStyleClass().add("auth-subtitle");
        sub.setWrapText(true);

        TextField userField = new TextField();
        userField.setPromptText("Registered username");
        userField.getStyleClass().add("form-field");

        TextField emailField = new TextField();
        emailField.setPromptText("Registered email address");
        emailField.getStyleClass().add("form-field");

        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("Minimum 8 characters");
        newPassField.getStyleClass().add("form-field");

        PasswordField confirmPassField = new PasswordField();
        confirmPassField.setPromptText("Re-enter new password");
        confirmPassField.getStyleClass().add("form-field");

        Label lblUser = new Label("Username");
        lblUser.getStyleClass().add("form-label");
        Label lblEmail = new Label("Email Address");
        lblEmail.getStyleClass().add("form-label");
        Label lblNew = new Label("New Password");
        lblNew.getStyleClass().add("form-label");
        Label lblConfirm = new Label("Confirm Password");
        lblConfirm.getStyleClass().add("form-label");

        container.getChildren().addAll(
                heading, sub,
                new VBox(5, lblUser, userField),
                new VBox(5, lblEmail, emailField),
                new VBox(5, lblNew, newPassField),
                new VBox(5, lblConfirm, confirmPassField)
        );

        dialog.getDialogPane().setContent(container);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != resetBtnType) {
            return;
        }

        String uname = userField.getText().trim();
        String mail = emailField.getText().trim();
        String np = newPassField.getText();
        String cp = confirmPassField.getText();

        if (uname.isEmpty() || mail.isEmpty() || np.isEmpty() || cp.isEmpty()) {
            AlertHelper.showWarning("Validation Error", "Please fill in all fields.");
            return;
        }
        if (np.length() < 8) {
            AlertHelper.showWarning("Validation Error", "New password must be at least 8 characters long.");
            return;
        }
        if (!np.equals(cp)) {
            AlertHelper.showWarning("Validation Error", "Passwords do not match.");
            return;
        }

        UserManager manager = null;
        try {
            manager = new UserManager();
            boolean updated = manager.resetPassword(uname, mail, np);
            if (updated) {
                AlertHelper.showInfo("Password Reset", "Password updated successfully! You can now sign in.");
            } else {
                AlertHelper.showError("Verification Failed", "No account found matching that username and email.");
            }
        } catch (SecurityException ex) {
            showError(ex.getMessage());
            AlertHelper.showWarning("Account Restricted", ex.getMessage());
        } catch (Exception ex) {
            AlertHelper.showError("Reset Error", ex.getMessage());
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
