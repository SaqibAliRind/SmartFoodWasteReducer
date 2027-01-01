package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.SettingsManager;
import com.smartfoodwaste.model.AppSettings;
import com.smartfoodwaste.model.FoodConstants;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;

public class SettingsController {

    @FXML private CheckBox darkThemeCheck;
    @FXML private Button themeBtn;
    @FXML private CheckBox notificationsEnabledCheck;
    @FXML private CheckBox expiryNotifCheck;
    @FXML private CheckBox donationNotifCheck;
    @FXML private CheckBox recipeNotifCheck;
    @FXML private CheckBox shoppingNotifCheck;
    @FXML private ComboBox<String> dateFormatCombo;
    @FXML private ComboBox<String> timeFormatCombo;
    @FXML private ComboBox<String> preferredUnitCombo;
    @FXML private CheckBox autoRefreshCheck;

    @FXML
    public void initialize() {
        dateFormatCombo.setItems(FXCollections.observableArrayList("yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy"));
        timeFormatCombo.setItems(FXCollections.observableArrayList("hh:mm:ss a", "HH:mm:ss"));
        preferredUnitCombo.setItems(FXCollections.observableArrayList(FoodConstants.UNITS));

        notificationsEnabledCheck.selectedProperty().addListener((o, ov, nv) -> {
            expiryNotifCheck.setDisable(!nv);
            donationNotifCheck.setDisable(!nv);
            recipeNotifCheck.setDisable(!nv);
            shoppingNotifCheck.setDisable(!nv);
        });

        loadSettings();
    }

    private void loadSettings() {
        if (!UserSession.isLoggedIn()) return;
        SettingsManager sm = new SettingsManager();
        try {
            AppSettings s = sm.loadMySettings();
            applyToForm(s);
        } catch (Exception ex) {
            AlertHelper.showError("Settings Error", ex.getMessage());
        } finally {
            sm.closeConnection();
        }
    }

    private void applyToForm(AppSettings s) {
        darkThemeCheck.setSelected(s.isDarkTheme());
        if (SceneManager.isDarkMode() != s.isDarkTheme()) {
            SceneManager.setDarkMode(s.isDarkTheme());
        }
        notificationsEnabledCheck.setSelected(s.isNotificationsEnabled());
        expiryNotifCheck.setSelected(s.isExpiryNotifications());
        donationNotifCheck.setSelected(s.isDonationNotifications());
        recipeNotifCheck.setSelected(s.isRecipeNotifications());
        shoppingNotifCheck.setSelected(s.isShoppingNotifications());
        dateFormatCombo.setValue(s.getDateFormat());
        timeFormatCombo.setValue(s.getTimeFormat());
        preferredUnitCombo.setValue(s.getPreferredUnit());
        autoRefreshCheck.setSelected(s.isAutoRefreshDashboard());
        updateThemeButtonLabel();
    }

    @FXML
    private void handleThemeCheckbox() {
        SceneManager.setDarkMode(darkThemeCheck.isSelected());
        updateThemeButtonLabel();
    }

    @FXML
    private void handleToggleTheme() {
        SceneManager.toggleDarkMode();
        darkThemeCheck.setSelected(SceneManager.isDarkMode());
        updateThemeButtonLabel();
    }

    @FXML
    private void handleSaveSettings() {
        SettingsManager sm = new SettingsManager();
        try {
            AppSettings s = new AppSettings();
            s.setOwnerUsername(UserSession.getCurrentUser().getUsername());
            s.setDarkTheme(darkThemeCheck.isSelected());
            s.setNotificationsEnabled(notificationsEnabledCheck.isSelected());
            s.setExpiryNotifications(expiryNotifCheck.isSelected());
            s.setDonationNotifications(donationNotifCheck.isSelected());
            s.setRecipeNotifications(recipeNotifCheck.isSelected());
            s.setShoppingNotifications(shoppingNotifCheck.isSelected());
            s.setDateFormat(dateFormatCombo.getValue());
            s.setTimeFormat(timeFormatCombo.getValue());
            s.setPreferredUnit(preferredUnitCombo.getValue());
            s.setAutoRefreshDashboard(autoRefreshCheck.isSelected());

            sm.saveMySettings(s);
            SceneManager.setDarkMode(s.isDarkTheme());
            AlertHelper.showInfo("Settings Saved", "Your preferences have been saved to MongoDB.");
        } catch (Exception ex) {
            AlertHelper.showError("Save Failed", ex.getMessage());
        } finally {
            sm.closeConnection();
        }
    }

    @FXML
    private void handleResetDefaults() {
        if (!AlertHelper.showConfirmation("Reset Settings", "Restore all preferences to default values?")) {
            return;
        }
        SettingsManager sm = new SettingsManager();
        try {
            AppSettings defaults = sm.resetToDefaults();
            applyToForm(defaults);
            AlertHelper.showInfo("Settings Reset", "Preferences restored to defaults.");
        } catch (Exception ex) {
            AlertHelper.showError("Reset Failed", ex.getMessage());
        } finally {
            sm.closeConnection();
        }
    }

    private void updateThemeButtonLabel() {
        if (themeBtn != null) {
            themeBtn.setText(SceneManager.isDarkMode() ? "Switch to Light Theme" : "Switch to Dark Theme");
        }
    }
}
