package com.smartfoodwaste.ui.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * Centralized JavaFX scene and view loader for consistent navigation and styling.
 */
public final class SceneManager {

    private static final String CSS_PATH = "/css/styles.css";
    private static final String DARK_CSS_PATH = "/css/dark-theme.css";
    private static Stage primaryStage;
    private static boolean darkMode = false;

    private SceneManager() {
    }

    public static void setPrimaryStage(Stage stage) {
        primaryStage = stage;
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    /**
     * Replaces the primary stage scene with the specified FXML view.
     */
    public static void switchScene(String fxmlPath, String title, double width, double height, boolean resizable) {
        try {
            FXMLLoader loader = new FXMLLoader(requireResource(fxmlPath));
            Parent root = loader.load();

            Scene scene = new Scene(root, width, height);
            applyStylesheet(scene);

            primaryStage.setTitle(title);
            primaryStage.setScene(scene);
            primaryStage.setResizable(resizable);
            primaryStage.centerOnScreen();
            if (!primaryStage.isShowing()) {
                primaryStage.show();
            }
        } catch (IOException e) {
            AlertHelper.showError("Navigation Error", "Unable to load screen: " + fxmlPath + "\n" + e.getMessage());
        }
    }

    /**
     * Loads an FXML sub-view and returns its root node (used inside the dashboard content area).
     */
    public static Parent loadView(String fxmlPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(requireResource(fxmlPath));
        return loader.load();
    }

    /**
     * Loads an FXML sub-view and returns its FXMLLoader so callers can access the controller.
     */
    public static FXMLLoader createLoader(String fxmlPath) {
        return new FXMLLoader(requireResource(fxmlPath));
    }

    public static void applyStylesheet(Scene scene) {
        URL cssUrl = SceneManager.class.getResource(CSS_PATH);
        if (cssUrl != null) {
            String externalForm = cssUrl.toExternalForm();
            if (!scene.getStylesheets().contains(externalForm)) {
                scene.getStylesheets().add(externalForm);
            }
        }
        URL darkUrl = SceneManager.class.getResource(DARK_CSS_PATH);
        if (darkUrl != null) {
            String darkForm = darkUrl.toExternalForm();
            if (darkMode) {
                if (!scene.getStylesheets().contains(darkForm)) {
                    scene.getStylesheets().add(darkForm);
                }
            } else {
                scene.getStylesheets().remove(darkForm);
            }
        }
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static boolean toggleDarkMode() {
        return setDarkMode(!darkMode);
    }

    public static boolean setDarkMode(boolean enabled) {
        darkMode = enabled;
        if (primaryStage != null && primaryStage.getScene() != null) {
            applyStylesheet(primaryStage.getScene());
        }
        return darkMode;
    }

    private static URL requireResource(String path) {
        URL url = SceneManager.class.getResource(path);
        if (url == null) {
            throw new IllegalStateException("FXML resource not found: " + path);
        }
        return url;
    }
}
