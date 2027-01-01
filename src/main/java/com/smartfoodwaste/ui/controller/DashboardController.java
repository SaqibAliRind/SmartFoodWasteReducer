package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.report.PDFReportGenerator;
import com.smartfoodwaste.service.ExpiryChecker;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import com.smartfoodwaste.ui.util.NotificationHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import com.smartfoodwaste.ui.util.SvgIconHelper;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class DashboardController {

    private static final DateTimeFormatter CLOCK_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy | hh:mm:ss a");

    @FXML private VBox sidebarPane;
    @FXML private StackPane brandLogoBox;
    @FXML private VBox brandTextBox;
    @FXML private VBox ecoBannerBox;

    @FXML private Button sidebarToggleBtn;
    @FXML private Label breadcrumbLabel;
    @FXML private Label headerTitleLabel;
    @FXML private TextField globalSearchField;
    @FXML private Label clockLabel;
    @FXML private Button themeToggleButton;
    @FXML private Button notifButton;
    @FXML private Label notifBadgeLabel;
    @FXML private HBox userPillBox;
    @FXML private Label usernameLabel;
    @FXML private Label roleBadgeLabel;

    @FXML private ScrollPane mainScrollPane;
    @FXML private StackPane contentContainer;
    @FXML private VBox notificationPopover;
    @FXML private VBox notificationListBox;
    @FXML private VBox profileMenuPopover;

    @FXML private Button navDashboard;
    @FXML private Button navInventory;
    @FXML private Button navAddFood;
    @FXML private Button navExpiry;
    @FXML private Button navSuggestions;
    @FXML private Button navDonate;
    @FXML private Button navDonationHistory;
    @FXML private Button navWaste;
    @FXML private Button navShopping;
    @FXML private Button navRecipes;
    @FXML private Button navAnalytics;
    @FXML private Button navReports;
    @FXML private Button navUsers;
    @FXML private Button navSettings;

    private List<Button> navButtons;
    private Timeline clockTimeline;
    private boolean sidebarCollapsed = false;

    @FXML
    public void initialize() {
        if (!UserSession.isLoggedIn()) {
            AlertHelper.showWarning("Session Required", "Please sign in first.");
            SceneManager.switchScene("/fxml/login.fxml", "Smart Food Waste Reducer - Login", 980, 620, true);
            return;
        }

        navButtons = List.of(
                navDashboard, navInventory, navAddFood, navExpiry, navSuggestions,
                navDonate, navDonationHistory, navWaste, navShopping, navRecipes,
                navAnalytics, navReports, navUsers, navSettings
        );

        setupIcons();
        navButtons.forEach(AnimationHelper::attachSidebarHover);
        setupUserHeader();
        applyRolePermissions();
        updateThemeButtonText();
        startClock();
        applySavedSettings();
        loadNotifications();
        openDashboardHome();
        triggerStartupExpiryNotification();
    }

    private void applySavedSettings() {
        com.smartfoodwaste.manager.SettingsManager sm = new com.smartfoodwaste.manager.SettingsManager();
        try {
            com.smartfoodwaste.model.AppSettings settings = sm.loadMySettings();
            if (SceneManager.isDarkMode() != settings.isDarkTheme()) {
                SceneManager.setDarkMode(settings.isDarkTheme());
                updateThemeButtonText();
            }
        } catch (Exception ignored) {
        } finally {
            sm.closeConnection();
        }
    }

    private void setupIcons() {
        brandLogoBox.getChildren().setAll(SvgIconHelper.icon(SvgIconHelper.LEAF, "#FFFFFF", 1.15));
        sidebarToggleBtn.setGraphic(SvgIconHelper.icon(SvgIconHelper.MENU, "#14532D", 0.85));
        notifButton.setGraphic(SvgIconHelper.icon(SvgIconHelper.BELL, "#14532D", 0.85));

        navDashboard.setGraphic(navIconBox(SvgIconHelper.DASHBOARD));
        navInventory.setGraphic(navIconBox(SvgIconHelper.INVENTORY));
        navAddFood.setGraphic(navIconBox(SvgIconHelper.PLUS));
        navExpiry.setGraphic(navIconBox(SvgIconHelper.CLOCK));
        navSuggestions.setGraphic(navIconBox(SvgIconHelper.SPARK));
        navDonate.setGraphic(navIconBox(SvgIconHelper.HEART));
        navDonationHistory.setGraphic(navIconBox(SvgIconHelper.HISTORY));
        navWaste.setGraphic(navIconBox(SvgIconHelper.TRASH));
        navShopping.setGraphic(navIconBox(SvgIconHelper.CART));
        navRecipes.setGraphic(navIconBox(SvgIconHelper.RECIPE));
        navAnalytics.setGraphic(navIconBox(SvgIconHelper.CHART));
        navReports.setGraphic(navIconBox(SvgIconHelper.REPORT));
        navUsers.setGraphic(navIconBox(SvgIconHelper.USERS));
        navSettings.setGraphic(navIconBox(SvgIconHelper.SETTINGS));

        for (Button btn : navButtons) {
            btn.setTooltip(new Tooltip(btn.getText()));
        }
    }

    private StackPane navIconBox(String svgPath) {
        StackPane box = new StackPane(SvgIconHelper.icon(svgPath, "#DCFCE7", 0.78));
        box.setMinSize(22, 22);
        box.setMaxSize(22, 22);
        return box;
    }

    @FXML
    private void toggleSidebar() {
        sidebarCollapsed = !sidebarCollapsed;
        double targetWidth = sidebarCollapsed ? 76 : 248;
        AnimationHelper.animateSidebarWidth(sidebarPane, targetWidth);
        brandTextBox.setVisible(!sidebarCollapsed);
        brandTextBox.setManaged(!sidebarCollapsed);
        ecoBannerBox.setVisible(!sidebarCollapsed);
        ecoBannerBox.setManaged(!sidebarCollapsed);

        for (Button btn : navButtons) {
            btn.setContentDisplay(sidebarCollapsed
                    ? javafx.scene.control.ContentDisplay.GRAPHIC_ONLY
                    : javafx.scene.control.ContentDisplay.LEFT);
        }
    }

    public void refreshNotifications() {
        loadNotifications();
    }

    private void loadNotifications() {
        notificationListBox.getChildren().clear();
        if (UserSession.isFoodDonor()) {
            String donSummary = NotificationHelper.buildDonationNotificationSummary();
            if (donSummary != null) {
                addNotifItem("Donation Update", donSummary, "pill-info");
                notifBadgeLabel.setText("1");
                notifBadgeLabel.setVisible(true);
                notifBadgeLabel.setManaged(true);
            } else {
                Label info = new Label("No pending donation requests.");
                info.getStyleClass().add("page-subtitle");
                notificationListBox.getChildren().add(info);
                notifBadgeLabel.setVisible(false);
                notifBadgeLabel.setManaged(false);
            }
            return;
        }
        int alertCount = 0;
        java.util.Set<String> seenIds = new java.util.HashSet<>();
        FoodManager manager = null;
        try {
            manager = new FoodManager();
            List<FoodItem> items = manager.getAllFood();
            for (FoodItem item : items) {
                if (!seenIds.add(item.getFoodId())) {
                    continue;
                }
                ExpiryStatus st = ExpiryChecker.getExpiryStatus(item);
                long days = ExpiryChecker.getDaysRemaining(item);
                if (st == ExpiryStatus.EXPIRED) {
                    addNotifItem("Expired: " + item.getName(), "Expired " + Math.abs(days) + " day(s) ago", "pill-expired");
                    alertCount++;
                } else if (st == ExpiryStatus.URGENT) {
                    addNotifItem("Urgent: " + item.getName(), days == 0 ? "Expires Today" : "In " + days + " day(s)", "pill-urgent");
                    alertCount++;
                } else if (st == ExpiryStatus.EXPIRING_SOON) {
                    addNotifItem("Expiring Soon: " + item.getName(), "In " + days + " day(s)", "pill-soon");
                    alertCount++;
                }
                if (alertCount >= 5) {
                    break;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }

        if (alertCount == 0) {
            Label empty = new Label("All inventory items are fresh.");
            empty.getStyleClass().add("page-subtitle");
            notificationListBox.getChildren().add(empty);
        }

        String donSummary = NotificationHelper.buildDonationNotificationSummary();
        if (donSummary != null) {
            addNotifItem("Donation Update", donSummary, "pill-info");
            alertCount++;
        }

        String recipeSummary = NotificationHelper.buildRecipeNotificationSummary();
        if (recipeSummary != null) {
            addNotifItem("Smart Recipes", recipeSummary, "pill-info");
            alertCount++;
        }

        if (alertCount == 0) {
            notifBadgeLabel.setVisible(false);
            notifBadgeLabel.setManaged(false);
        } else {
            notifBadgeLabel.setText(String.valueOf(alertCount));
            notifBadgeLabel.setVisible(true);
            notifBadgeLabel.setManaged(true);
        }
    }

    private void addNotifItem(String title, String sub, String pillClass) {
        HBox row = new HBox(8);
        row.getStyleClass().add("activity-row");
        VBox text = new VBox(2);
        Label t = new Label(title);
        t.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        Label s = new Label(sub);
        s.getStyleClass().add("page-subtitle");
        text.getChildren().addAll(t, s);
        row.getChildren().add(text);
        row.setOnMouseClicked(e -> {
            closeOverlays();
            openExpiry();
        });
        notificationListBox.getChildren().add(row);
    }

    @FXML
    private void toggleNotifications() {
        profileMenuPopover.setVisible(false);
        profileMenuPopover.setManaged(false);
        boolean show = !notificationPopover.isVisible();
        notificationPopover.setVisible(show);
        notificationPopover.setManaged(show);
        if (show) {
            AnimationHelper.playPopoverEntrance(notificationPopover);
        }
    }

    @FXML
    private void toggleProfileMenu() {
        notificationPopover.setVisible(false);
        notificationPopover.setManaged(false);
        boolean show = !profileMenuPopover.isVisible();
        profileMenuPopover.setVisible(show);
        profileMenuPopover.setManaged(show);
        if (show) {
            AnimationHelper.playPopoverEntrance(profileMenuPopover);
        }
    }

    @FXML
    public void closeOverlays() {
        notificationPopover.setVisible(false);
        notificationPopover.setManaged(false);
        profileMenuPopover.setVisible(false);
        profileMenuPopover.setManaged(false);
    }

    @FXML
    private void handleGlobalSearch() {
        String q = globalSearchField.getText() != null ? globalSearchField.getText().trim().toLowerCase() : "";
        if (q.contains("recipe")) {
            openRecipes();
        } else if (q.contains("donat")) {
            openDonation();
        } else if (q.contains("expir")) {
            openExpiry();
        } else if (q.contains("analytic") || q.contains("chart")) {
            openAnalytics();
        } else {
            openInventory();
        }
    }

    private void triggerStartupExpiryNotification() {
        Thread notifier = new Thread(() -> {
            String summary = NotificationHelper.buildExpirySummary();
            if (summary != null) {
                NotificationHelper.notifyDesktopOncePerSession("Smart Food Waste Reducer - Expiry Alert", summary);
            }
            String donSummary = NotificationHelper.buildDonationNotificationSummary();
            if (donSummary != null) {
                NotificationHelper.notifyDesktopOncePerSession("Smart Food Waste Reducer - Donations", donSummary);
            }
            String recipeSummary = NotificationHelper.buildRecipeNotificationSummary();
            if (recipeSummary != null) {
                NotificationHelper.notifyDesktopOncePerSession("Smart Food Waste Reducer - Smart Recipes", recipeSummary);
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
        usernameLabel.setText(currentUser.getFullName());
        if (userPillBox != null && userPillBox.getChildren().size() == 2) {
            userPillBox.getChildren().add(0, FoodIconHelper.createUserAvatar(currentUser.getUsername(), 14));
        }
        boolean admin = UserSession.isAdmin();
        roleBadgeLabel.setText(currentUser.getRoleEnum().getDisplayName().toUpperCase());
        roleBadgeLabel.getStyleClass().removeAll("role-badge-admin", "role-badge-user");
        roleBadgeLabel.getStyleClass().add(admin ? "role-badge-admin" : "role-badge-user");
    }

    private void applyRolePermissions() {
        boolean admin = UserSession.isAdmin();
        boolean donor = UserSession.isFoodDonor();
        boolean regular = UserSession.isRegularUser();

        // Admin-only User Management
        setNavVisibility(navUsers, admin);

        if (donor) {
            // FOOD_DONOR: Dashboard, My Donations, Donation History, Settings
            setNavVisibility(navDashboard, true);
            setNavVisibility(navDonate, true);
            navDonate.setText("My Donations");
            setNavVisibility(navDonationHistory, true);
            setNavVisibility(navSettings, true);

            setNavVisibility(navInventory, false);
            setNavVisibility(navAddFood, false);
            setNavVisibility(navExpiry, false);
            setNavVisibility(navSuggestions, false);
            setNavVisibility(navWaste, false);
            setNavVisibility(navShopping, false);
            setNavVisibility(navRecipes, false);
            setNavVisibility(navAnalytics, true);
            setNavVisibility(navReports, true);
        } else {
            // ADMIN & REGULAR_USER
            setNavVisibility(navDashboard, true);
            setNavVisibility(navInventory, true);
            setNavVisibility(navAddFood, true);
            setNavVisibility(navExpiry, true);
            setNavVisibility(navSuggestions, true);
            setNavVisibility(navDonate, true);
            setNavVisibility(navDonationHistory, admin || regular);
            setNavVisibility(navWaste, true);
            setNavVisibility(navShopping, true);
            setNavVisibility(navRecipes, true);
            setNavVisibility(navAnalytics, true);
            setNavVisibility(navReports, true);
            setNavVisibility(navSettings, true);
        }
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
        User currentUser = UserSession.getCurrentUser();
        String dashboardFxml = currentUser != null ? currentUser.getDashboardView() : "/fxml/dashboard-home.fxml";
        loadPage(dashboardFxml,
                "Dashboard",
                "Smart Food Waste  ›  Dashboard",
                navDashboard,
                controller -> {
                    if (controller instanceof DashboardChildController child) {
                        child.setParentDashboard(this);
                    }
                });
    }

    @FXML
    public void openUserManagement() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Administrators can access User Management.");
            return;
        }
        loadPage("/fxml/user-management.fxml",
                "User Management",
                "Smart Food Waste  ›  User Management",
                navUsers,
                null);
    }

    @FXML
    public void openInventory() {
        if (UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors do not have access to Food Inventory.");
            return;
        }
        loadPage("/fxml/food-inventory.fxml",
                "Food Inventory",
                "Smart Food Waste  ›  Food Inventory",
                navInventory,
                null);
    }

    @FXML
    public void openAddFood() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot add food inventory.");
            return;
        }
        loadPage("/fxml/add-food.fxml",
                "Add New Food",
                "Smart Food Waste  ›  Add Food",
                navAddFood,
                null);
    }

    @FXML
    public void openExpiry() {
        loadPage("/fxml/expiry-tracking.fxml",
                "Expiry Tracking",
                "Smart Food Waste  ›  Expiry Tracking",
                navExpiry,
                null);
    }

    @FXML
    public void openSuggestions() {
        loadPage("/fxml/smart-suggestions.fxml",
                "Smart Suggestions",
                "Smart Food Waste  ›  Smart Suggestions",
                navSuggestions,
                null);
    }

    @FXML
    public void openAnalytics() {
        loadPage("/fxml/food-analytics.fxml",
                "Food Analytics",
                "Smart Food Waste  ›  Food Analytics",
                navAnalytics,
                null);
    }

    @FXML
    public void handleGeneratePdf() {
        loadPage("/fxml/reports.fxml",
                "Reports & Exports",
                "Smart Food Waste  ›  Reports",
                navReports,
                null);
    }

    @FXML
    public void openDonation() {
        loadPage("/fxml/donation-form.fxml",
                "Food Donations",
                "Smart Food Waste  ›  Donations",
                navDonate,
                null);
    }

    @FXML
    public void openDonationHistory() {
        if (!UserSession.isLoggedIn()) {
            AlertHelper.showError("Access Denied", "Please sign in first.");
            return;
        }
        String title = UserSession.isRegularUser() ? "My Donation Requests"
                : (UserSession.isFoodDonor() ? "My Donation History" : "All Donations & Requests");
        loadPage("/fxml/donation-history.fxml",
                title,
                "Smart Food Waste  ›  " + title,
                navDonationHistory,
                null);
    }

    @FXML
    public void openWasteTracking() {
        if (UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot access waste tracking.");
            return;
        }
        loadPage("/fxml/waste-tracking.fxml",
                "Waste Tracking",
                "Smart Food Waste  ›  Waste Tracking",
                navWaste,
                null);
    }

    @FXML
    public void openShoppingList() {
        if (UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot access personal shopping lists.");
            return;
        }
        loadPage("/fxml/shopping-list.fxml",
                "Shopping List",
                "Smart Food Waste  ›  Shopping List",
                navShopping,
                null);
    }

    @FXML
    public void openRecipes() {
        loadPage("/fxml/recipe-suggestions.fxml",
                "Recipe Suggestions",
                "Smart Food Waste  ›  Recipe Suggestions",
                navRecipes,
                null);
    }

    @FXML
    public void openSettings() {
        loadPage("/fxml/settings.fxml",
                "Settings",
                "Smart Food Waste  ›  Settings",
                navSettings,
                null);
    }

    @FXML
    public void openProfile() {
        loadPage("/fxml/profile.fxml",
                "My Profile & Security",
                "Smart Food Waste  ›  Profile",
                null,
                null);
    }

    @FXML
    private void handleLogout() {
        closeOverlays();
        boolean confirmed = AlertHelper.showConfirmation(
                "Confirm Logout",
                "Are you sure you want to log out?"
        );
        if (confirmed) {
            if (clockTimeline != null) {
                clockTimeline.stop();
            }
            UserSession.logout();
            SceneManager.switchScene("/fxml/login.fxml", "Smart Food Waste Reducer - Login", 980, 620, true);
        }
    }

    private void loadPage(String fxmlPath, String title, String breadcrumb, Button activeButton,
                          java.util.function.Consumer<Object> controllerInitializer) {
        closeOverlays();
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
            breadcrumbLabel.setText(breadcrumb);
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
