package com.smartfoodwaste.ui.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Utility for displaying consistent JavaFX Alert dialogs.
 */
public final class AlertHelper {

    private AlertHelper() {
    }

    public static void showInfo(String title, String message) {
        showAlert(Alert.AlertType.INFORMATION, title, message);
    }

    public static void showWarning(String title, String message) {
        showAlert(Alert.AlertType.WARNING, title, message);
    }

    public static void showError(String title, String message) {
        showAlert(Alert.AlertType.ERROR, title, message);
    }

    public static boolean showConfirmation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        attachOwner(alert);

        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    private static void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        attachOwner(alert);
        alert.showAndWait();
    }

    private static void attachOwner(Alert alert) {
        Window owner = SceneManager.getPrimaryStage();
        if (owner != null && owner.isShowing()) {
            alert.initOwner(owner);
        }
        if (alert.getDialogPane() != null && alert.getDialogPane().getScene() != null) {
            SceneManager.applyStylesheet(alert.getDialogPane().getScene());
        }
    }
}
