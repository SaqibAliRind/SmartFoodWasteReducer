package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.manager.RecipeManager;
import com.smartfoodwaste.manager.ShoppingListManager;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.manager.WasteManager;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.WasteRecord;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class AdminDashboardController implements DashboardChildController {

    @FXML private Label heroDateLabel;
    @FXML private Label welcomeTitleLabel;
    @FXML private StackPane heroEmblemBox;

    @FXML private VBox cardTotalUsers;
    @FXML private VBox cardActiveUsers;
    @FXML private VBox cardInactiveUsers;
    @FXML private VBox cardRegularUsers;
    @FXML private VBox cardDonors;
    @FXML private VBox cardFoods;
    @FXML private VBox cardDonations;
    @FXML private VBox cardExpiring;

    @FXML private Label totalUsersLabel;
    @FXML private Label activeUsersLabel;
    @FXML private Label inactiveUsersLabel;
    @FXML private Label regularUsersLabel;
    @FXML private Label donorUsersLabel;
    @FXML private Label totalFoodsLabel;
    @FXML private Label totalDonationsLabel;
    @FXML private Label expiringCountLabel;
    @FXML private Label activeDonationsLabel;
    @FXML private Label completedDonationsLabel;
    @FXML private Label pendingRequestsLabel;
    @FXML private Label totalWasteQtyLabel;
    @FXML private Label totalWasteLossLabel;
    @FXML private Label totalRecipesLabel;
    @FXML private Label totalShoppingListsLabel;
    @FXML private Label totalShoppingItemsLabel;
    @FXML private Label totalInventoryValueLabel;
    @FXML private Label donationCompletionRateLabel;

    @FXML private PieChart rolePieChart;
    @FXML private BarChart<String, Number> statusBarChart;
    @FXML private VBox recentUsersBox;
    @FXML private VBox recentActivityBox;

    private DashboardController parentDashboard;

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Administrator privileges required.");
            return;
        }
        User user = UserSession.getCurrentUser();
        welcomeTitleLabel.setText("Welcome, " + (user != null ? user.getFullName() : "Administrator") + "!");
        heroDateLabel.setText("Admin Center  •  " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy")));
        AnimationHelper.playGentleFloat(heroEmblemBox);

        List<VBox> cards = List.of(cardTotalUsers, cardActiveUsers, cardInactiveUsers, cardRegularUsers,
                cardDonors, cardFoods, cardDonations, cardExpiring);
        cards.forEach(AnimationHelper::attachCardHover);
        AnimationHelper.playStaggeredEntrance(cards);

        refreshData();
    }

    @FXML
    public void refreshData() {
        UserManager userManager = null;
        FoodManager foodManager = null;
        DonationManager donationManager = null;
        WasteManager wasteManager = null;
        RecipeManager recipeManager = null;
        ShoppingListManager shoppingListManager = null;

        try {
            userManager = new UserManager();
            foodManager = new FoodManager();
            donationManager = new DonationManager();
            wasteManager = new WasteManager();
            recipeManager = new RecipeManager();
            shoppingListManager = new ShoppingListManager();

            List<User> users = userManager.getAllUsers();
            List<FoodItem> foods = foodManager.getAllFood();
            List<Donation> donations = donationManager.getAllDonations();
            List<WasteRecord> wasteRecords = wasteManager.getAllWasteRecords();
            int donationsCount = donations.size();

            int active = 0;
            int inactive = 0;
            int suspended = 0;
            int admins = 0;
            int regulars = 0;
            int donors = 0;

            for (User u : users) {
                if (u.getAccountStatus() == AccountStatus.ACTIVE) active++;
                else if (u.getAccountStatus() == AccountStatus.INACTIVE) inactive++;
                else suspended++;

                if (u.getRoleEnum() == Role.ADMIN) admins++;
                else if (u.getRoleEnum() == Role.FOOD_DONOR) donors++;
                else regulars++;
            }

            int expiringOrExpired = 0;
            LocalDate today = LocalDate.now();
            for (FoodItem f : foods) {
                try {
                    if (ChronoUnit.DAYS.between(today, LocalDate.parse(f.getExpiryDate())) <= 7) {
                        expiringOrExpired++;
                    }
                } catch (Exception ignored) {
                }
            }

            AnimationHelper.playCountUp(totalUsersLabel, users.size(), "");
            AnimationHelper.playCountUp(activeUsersLabel, active, "");
            AnimationHelper.playCountUp(inactiveUsersLabel, inactive + suspended, "");
            AnimationHelper.playCountUp(regularUsersLabel, regulars, "");
            AnimationHelper.playCountUp(donorUsersLabel, donors, "");
            AnimationHelper.playCountUp(totalFoodsLabel, foods.size(), "");
            AnimationHelper.playCountUp(totalDonationsLabel, donationsCount, "");
            AnimationHelper.playCountUp(expiringCountLabel, expiringOrExpired, "");

            long activeDon = donations.stream().filter(d -> d.getDonationStatus().isActiveReservation()).count();
            long completedDon = donations.stream().filter(d -> d.getDonationStatus() == DonationStatus.COMPLETED).count();
            long pendingReq = donations.stream().filter(d -> d.getDonationStatus() == DonationStatus.REQUESTED).count();
            int totalWasteQty = wasteManager.getTotalWastedQuantity(wasteRecords);
            String totalLoss = "$" + wasteManager.getTotalEstimatedLoss(wasteRecords).toPlainString();

            if (activeDonationsLabel != null) AnimationHelper.playCountUp(activeDonationsLabel, (int) activeDon, "");
            if (completedDonationsLabel != null) AnimationHelper.playCountUp(completedDonationsLabel, (int) completedDon, "");
            if (pendingRequestsLabel != null) AnimationHelper.playCountUp(pendingRequestsLabel, (int) pendingReq, "");
            if (totalWasteQtyLabel != null) AnimationHelper.playCountUp(totalWasteQtyLabel, totalWasteQty, "");
            if (totalWasteLossLabel != null) totalWasteLossLabel.setText(totalLoss);

            if (totalRecipesLabel != null) AnimationHelper.playCountUp(totalRecipesLabel, (int) recipeManager.getTotalRecipeCount(), "");
            if (totalShoppingListsLabel != null) AnimationHelper.playCountUp(totalShoppingListsLabel, (int) shoppingListManager.getTotalShoppingListCount(), "");
            if (totalShoppingItemsLabel != null) AnimationHelper.playCountUp(totalShoppingItemsLabel, (int) shoppingListManager.getTotalShoppingItemCount(), "");

            java.math.BigDecimal invVal = foods.stream()
                    .filter(f -> f.getPurchasePrice() != null && f.getPurchasePrice().compareTo(java.math.BigDecimal.ZERO) > 0)
                    .map(f -> f.getPurchasePrice().multiply(java.math.BigDecimal.valueOf(Math.max(0, f.getQuantity()))))
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add)
                    .setScale(2, java.math.RoundingMode.HALF_UP);
            double completionRate = donationsCount > 0
                    ? Math.round((completedDon * 1000.0) / donationsCount) / 10.0 : 0.0;
            if (totalInventoryValueLabel != null) totalInventoryValueLabel.setText("$" + invVal.toPlainString());
            if (donationCompletionRateLabel != null) donationCompletionRateLabel.setText(completionRate + "%");

            rolePieChart.setData(FXCollections.observableArrayList(
                    new PieChart.Data("Admin (" + admins + ")", admins),
                    new PieChart.Data("Regular User (" + regulars + ")", regulars),
                    new PieChart.Data("Food Donor (" + donors + ")", donors)
            ));

            statusBarChart.getData().clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().add(new XYChart.Data<>("Active", active));
            series.getData().add(new XYChart.Data<>("Inactive", inactive));
            series.getData().add(new XYChart.Data<>("Suspended", suspended));
            statusBarChart.getData().add(series);

            renderRecentUsers(users);
            renderRecentFoods(foods);

        } catch (Exception ex) {
            AlertHelper.showError("Admin Dashboard Error", ex.getMessage());
        } finally {
            if (userManager != null) userManager.closeConnection();
            if (foodManager != null) foodManager.closeConnection();
            if (donationManager != null) donationManager.closeConnection();
            if (wasteManager != null) wasteManager.closeConnection();
            if (recipeManager != null) recipeManager.closeConnection();
            if (shoppingListManager != null) shoppingListManager.closeConnection();
        }
    }

    private void renderRecentUsers(List<User> users) {
        recentUsersBox.getChildren().clear();
        int start = Math.max(0, users.size() - 4);
        for (int i = users.size() - 1; i >= start; i--) {
            User u = users.get(i);
            HBox row = new HBox(10);
            row.getStyleClass().add("activity-row");
            row.setAlignment(Pos.CENTER_LEFT);

            Label name = new Label(u.getFullName() + " (@" + u.getUsername() + ")");
            name.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px;");
            Label role = new Label(u.getRoleEnum().getDisplayName());
            role.getStyleClass().add("page-subtitle");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label status = new Label(u.getAccountStatus().getDisplayName());
            status.getStyleClass().add(u.getAccountStatus() == AccountStatus.ACTIVE ? "pill-available" : "pill-expired");

            row.getChildren().addAll(FoodIconHelper.createUserAvatar(u.getUsername(), 14),
                    new VBox(2, name, role), spacer, status);
            recentUsersBox.getChildren().add(row);
        }
    }

    private void renderRecentFoods(List<FoodItem> foods) {
        recentActivityBox.getChildren().clear();
        int start = Math.max(0, foods.size() - 4);
        for (int i = foods.size() - 1; i >= start; i--) {
            FoodItem f = foods.get(i);
            HBox row = new HBox(10);
            row.getStyleClass().add("activity-row");
            row.setAlignment(Pos.CENTER_LEFT);
            Label meta = new Label("Qty: " + f.getQuantity() + " • Exp: " + f.getExpiryDate());
            meta.getStyleClass().add("page-subtitle");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label pill = new Label(f.getStatus());
            pill.getStyleClass().add("Available".equalsIgnoreCase(f.getStatus()) ? "pill-available" : "pill-used");
            row.getChildren().addAll(new VBox(2, FoodIconHelper.createFoodNameCell(f.getName(), f.getCategory(), f.getIcon()), meta), spacer, pill);
            recentActivityBox.getChildren().add(row);
        }
    }

    @FXML private void handleOpenUsers() { if (parentDashboard != null) parentDashboard.openUserManagement(); }
    @FXML private void handleOpenInventory() { if (parentDashboard != null) parentDashboard.openInventory(); }
    @FXML private void handleOpenDonationHistory() { if (parentDashboard != null) parentDashboard.openDonationHistory(); }
    @FXML private void handleOpenExpiry() { if (parentDashboard != null) parentDashboard.openExpiry(); }
}
