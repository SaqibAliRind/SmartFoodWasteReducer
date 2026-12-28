package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.report.PDFReportGenerator;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import com.smartfoodwaste.ui.util.NotificationHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardController {

    private static final DateTimeFormatter CLOCK_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy | hh:mm:ss a");

    @FXML private Label headerTitleLabel;
    @FXML private Label headerSubtitleLabel;
    @FXML private Label clockLabel;
    @FXML private HBox userPillBox;
    @FXML private Label usernameLabel;
    @FXML private Label roleBadgeLabel;
    @FXML private Button themeToggleButton;
    @FXML private ScrollPane mainScrollPane;
    @FXML private StackPane contentContainer;

    @FXML private Button navDashboard;
    @FXML private Button navInventory;
    @FXML private Button navAddFood;
    @FXML private Button navExpiry;
    @FXML private Button navSuggestions;
    @FXML private Button navAnalytics;
    @FXML private Button navReports;
    @FXML private Button navDonate;
    @FXML private Button navDonationHistory;
    @FXML private Button navRecipes;
    @FXML private Button navProfile;

    private List<Button> navButtons;
    private Timeline clockTimeline;

    @FXML
    public void initialize() {
        if (!UserSession.isLoggedIn()) {
            AlertHelper.showWarning("Session Required", "Please sign in first.");
            SceneManager.switchScene("/fxml/login.fxml", "Smart Food Waste Reducer - Login", 960, 600, true);
            return;
        }

        navButtons = List.of(
                navDashboard, navInventory, navAddFood, navExpiry, navSuggestions,
                navAnalytics, navReports, navDonate, navDonationHistory, navRecipes, navProfile
        );
        navButtons.forEach(AnimationHelper::attachSidebarHover);

        setupUserHeader();
        applyRolePermissions();
        updateThemeButtonText();
        startClock();
        openDashboardHome();
        triggerStartupExpiryNotification();
    }

    private void triggerStartupExpiryNotification() {
        Thread notifier = new Thread(() -> {
            String summary = NotificationHelper.buildExpirySummary();
            if (summary != null) {
                NotificationHelper.notifyDesktopIfSupported("Smart Food Waste Reducer - Expiry Alert", summary);
            }
        });
        notifier.setDaemon(true);
        notifier.start();
    }

    @FXML
    private void handleToggleTheme() {
        SceneManager.toggleDarkMode();
        updateThemeButtonText();
    }

    private void updateThemeButtonText() {
        if (themeToggleButton != null) {
            themeToggleButton.setText(SceneManager.isDarkMode() ? "☀ Light" : "🌙 Dark");
        }
    }

    private void setupUserHeader() {
        User currentUser = UserSession.getCurrentUser();
        usernameLabel.setText(currentUser.getUsername());
        if (userPillBox != null && userPillBox.getChildren().size() == 2) {
            userPillBox.getChildren().add(0, FoodIconHelper.createUserAvatar(currentUser.getUsername(), 12));
        }
        boolean admin = UserSession.isAdmin();
        roleBadgeLabel.setText(admin ? "ADMIN" : "USER");
        roleBadgeLabel.getStyleClass().removeAll("role-badge-admin", "role-badge-user");
        roleBadgeLabel.getStyleClass().add(admin ? "role-badge-admin" : "role-badge-user");
    }

    private void applyRolePermissions() {
        boolean admin = UserSession.isAdmin();
        setNavVisibility(navAddFood, admin);
        setNavVisibility(navReports, admin);
        setNavVisibility(navDonationHistory, admin);
    }

    private void setNavVisibility(Button button, boolean visible) {
        button.setVisible(visible);
        button.setManaged(visible);
        button.setDisable(!visible);
    }

    private void startClock() {
        clockLabel.setText(LocalDateTime.now().format(CLOCK_FORMAT));
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                clockLabel.setText(LocalDateTime.now().format(CLOCK_FORMAT))
        ));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockTimeline.play();
    }

    @FXML
    public void openDashboardHome() {
        loadPage("/fxml/dashboard-home.fxml",
                "Dashboard Overview",
                "Monitor food inventory, track expiry dates, and reduce waste.",
                navDashboard,
                controller -> {
                    if (controller instanceof DashboardHomeController homeController) {
                        homeController.setParentDashboard(this);
                    }
                });
    }

    @FXML
    public void openInventory() {
        loadPage("/fxml/food-inventory.fxml",
                "Food Inventory Management",
                "View, search, sort, update, or delete food records.",
                navInventory,
                null);
    }

    @FXML
    public void openAddFood() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin users can add new food items.");
            return;
        }
        loadPage("/fxml/add-food.fxml",
                "Add New Food Item",
                "Register a new food item into the MongoDB inventory.",
                navAddFood,
                null);
    }

    @FXML
    public void openExpiry() {
        loadPage("/fxml/expiry-tracking.fxml",
                "Expiry & Stock Tracking",
                "Monitor expired items, items expiring within 7 days, and low-stock alerts.",
                navExpiry,
                null);
    }

    @FXML
    public void openSuggestions() {
        loadPage("/fxml/smart-suggestions.fxml",
                "Food Suggestions",
                "Use-soon reminders and meal ideas based on your food inventory.",
                navSuggestions,
                null);
    }

    @FXML
    public void openAnalytics() {
        loadPage("/fxml/food-analytics.fxml",
                "Food Analytics",
                "Charts for food status, usage, and categories.",
                navAnalytics,
                null);
    }

    @FXML
    public void handleGeneratePdf() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin users can generate PDF reports.");
            return;
        }
        try {
            PDFReportGenerator generator = new PDFReportGenerator();
            generator.generatePDFReport();
            AlertHelper.showInfo(
                    "PDF Report Generated",
                    "FoodWasteReport.pdf has been generated successfully in the project folder."
            );
        } catch (SecurityException ex) {
            AlertHelper.showError("Access Denied", ex.getMessage());
        } catch (Exception ex) {
            AlertHelper.showError("PDF Report Error", "Failed to generate PDF report: " + ex.getMessage());
        }
    }

    @FXML
    public void openDonation() {
        loadPage("/fxml/donation-form.fxml",
                "Food Donation",
                "Record surplus food donations for people in need.",
                navDonate,
                null);
    }

    @FXML
    public void openDonationHistory() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin users can view donation history.");
            return;
        }
        loadPage("/fxml/donation-history.fxml",
                "Donation History",
                "Review all recorded food donations from MongoDB.",
                navDonationHistory,
                null);
    }

    @FXML
    public void openRecipes() {
        loadPage("/fxml/recipe-suggestions.fxml",
                "Recipe Suggestions",
                "Discover recipes using currently available food ingredients.",
                navRecipes,
                null);
    }

    @FXML
    public void openProfile() {
        loadPage("/fxml/profile.fxml",
                "My Profile & Security",
                "View your account details and update your password.",
                navProfile,
                null);
    }

    @FXML
    private void handleLogout() {
        boolean confirmed = AlertHelper.showConfirmation(
                "Confirm Logout",
                "Are you sure you want to log out?"
        );
        if (confirmed) {
            if (clockTimeline != null) {
                clockTimeline.stop();
            }
            UserSession.logout();
            SceneManager.switchScene("/fxml/login.fxml", "Smart Food Waste Reducer - Login", 960, 600, true);
        }
    }

    private void loadPage(String fxmlPath, String title, String subtitle, Button activeButton,
                          java.util.function.Consumer<Object> controllerInitializer) {
        try {
            FXMLLoader loader = SceneManager.createLoader(fxmlPath);
            Parent view = loader.load();
            if (controllerInitializer != null) {
                controllerInitializer.accept(loader.getController());
            }
            contentContainer.getChildren().setAll(view);
            if (mainScrollPane != null) {
                mainScrollPane.setVvalue(0);
            }
            AnimationHelper.playEntrance(view);
            headerTitleLabel.setText(title);
            headerSubtitleLabel.setText(subtitle);
            setActiveNav(activeButton);
        } catch (IOException | IllegalStateException ex) {
            AlertHelper.showError("View Load Error", "Could not load " + title + ":\n" + ex.getMessage());
        }
    }

    private void setActiveNav(Button active) {
        for (Button btn : navButtons) {
            btn.getStyleClass().remove("sidebar-nav-btn-active");
        }
        if (active != null && !active.getStyleClass().contains("sidebar-nav-btn-active")) {
            active.getStyleClass().add("sidebar-nav-btn-active");
        }
    }
}
