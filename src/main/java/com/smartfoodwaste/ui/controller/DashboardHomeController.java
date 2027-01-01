package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.manager.ShoppingListManager;
import com.smartfoodwaste.manager.WasteManager;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.RecipeSuggestion;
import com.smartfoodwaste.model.ShoppingList;
import com.smartfoodwaste.model.ShoppingListItem;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.WasteRecord;
import com.smartfoodwaste.service.ExpiryChecker;
import com.smartfoodwaste.service.RecipeSuggestionEngine;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import com.smartfoodwaste.ui.util.SvgIconHelper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class DashboardHomeController implements DashboardChildController {

    @FXML private Label heroDateLabel;
    @FXML private Label welcomeTitleLabel;
    @FXML private StackPane heroEmblemBox;

    @FXML private VBox cardTotal;
    @FXML private VBox cardAvailable;
    @FXML private VBox cardFresh;
    @FXML private VBox cardSoon;
    @FXML private VBox cardUrgent;
    @FXML private VBox cardExpired;

    @FXML private HBox iconTotalBox;
    @FXML private HBox iconAvailableBox;
    @FXML private HBox iconFreshBox;
    @FXML private HBox iconSoonBox;
    @FXML private HBox iconUrgentBox;
    @FXML private HBox iconExpiredBox;

    @FXML private Label totalRecordsLabel;
    @FXML private Label availableCountLabel;
    @FXML private Label freshCountLabel;
    @FXML private Label expiringSoonCountLabel;
    @FXML private Label urgentCountLabel;
    @FXML private Label expiredCountLabel;

    @FXML private BarChart<String, Number> usageBarChart;
    @FXML private PieChart categoryPieChart;

    @FXML private Button quickAddButton;
    @FXML private Button quickWasteButton;
    @FXML private Button quickDonateButton;
    @FXML private Button quickRecipesButton;

    @FXML private VBox recentActivityBox;
    @FXML private VBox expiryAlertsBox;

    @FXML private Label impactValueLabel;
    @FXML private Label utilizationLabel;
    @FXML private ProgressBar utilizationProgress;

    @FXML private Label myWasteRecordsLabel;
    @FXML private Label myWastedQtyLabel;
    @FXML private Label myWasteLossLabel;
    @FXML private Label myRequestsCountLabel;
    @FXML private Label myPendingRequestsLabel;

    @FXML private Label myRecipeSuggestionsLabel;
    @FXML private Label myHighMatchRecipesLabel;
    @FXML private Label myNearExpiryIngredientsLabel;
    @FXML private Label myPendingShoppingLabel;
    @FXML private Label myPurchasedShoppingLabel;

    private DashboardController parentDashboard;
    private List<FoodItem> cachedFoodList = new ArrayList<>();

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        User currentUser = UserSession.getCurrentUser();
        String name = currentUser != null ? currentUser.getFullName() : "User";
        welcomeTitleLabel.setText("Welcome Back, " + name + "!");
        heroDateLabel.setText("Personal Inventory Dashboard  •  "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy")));

        AnimationHelper.playGentleFloat(heroEmblemBox);

        iconTotalBox.getChildren().setAll(SvgIconHelper.badge(SvgIconHelper.INVENTORY, "#DCFCE7", "#14532D", 16));
        iconAvailableBox.getChildren().setAll(SvgIconHelper.badge(SvgIconHelper.LEAF, "#DCFCE7", "#16A34A", 16));
        iconFreshBox.getChildren().setAll(SvgIconHelper.badge(SvgIconHelper.RECYCLE, "#DCFCE7", "#16A34A", 16));
        iconSoonBox.getChildren().setAll(SvgIconHelper.badge(SvgIconHelper.CLOCK, "#FEF3C7", "#D97706", 16));
        iconUrgentBox.getChildren().setAll(SvgIconHelper.badge(SvgIconHelper.BELL, "#FFEDD5", "#C2410C", 16));
        iconExpiredBox.getChildren().setAll(SvgIconHelper.badge(SvgIconHelper.TRASH, "#FEE2E2", "#DC2626", 16));

        List<VBox> kpiCards = List.of(cardTotal, cardAvailable, cardFresh, cardSoon, cardUrgent, cardExpired);
        kpiCards.forEach(AnimationHelper::attachCardHover);
        AnimationHelper.playStaggeredEntrance(kpiCards);

        boolean canManageInventory = UserSession.isLoggedIn() && !UserSession.isFoodDonor();
        quickAddButton.setVisible(canManageInventory);
        quickAddButton.setManaged(canManageInventory);
        quickAddButton.setDisable(!canManageInventory);

        quickAddButton.setGraphic(SvgIconHelper.icon(SvgIconHelper.PLUS, "#FFFFFF", 0.72));
        quickWasteButton.setGraphic(SvgIconHelper.icon(SvgIconHelper.TRASH, "#14532D", 0.72));
        quickDonateButton.setGraphic(SvgIconHelper.icon(SvgIconHelper.HEART, "#FFFFFF", 0.72));
        quickRecipesButton.setGraphic(SvgIconHelper.icon(SvgIconHelper.RECIPE, "#14532D", 0.72));

        List.of(quickAddButton, quickWasteButton, quickDonateButton, quickRecipesButton)
                .forEach(AnimationHelper::attachButtonPress);

        refreshData();
    }

    @FXML
    public void refreshData() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            return;
        }
        FoodManager manager = null;
        try {
            manager = new FoodManager();
            cachedFoodList = manager.getAllFood();
            updateMetricsAndCharts(cachedFoodList);
            updateRecentActivity(cachedFoodList);
            updateExpiryAlerts(cachedFoodList);
            updatePhase5PersonalStats();
            updatePhase6PersonalStats(cachedFoodList);
        } catch (Exception ex) {
            AlertHelper.showError("Dashboard Error", "Failed to load MongoDB statistics: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private void updatePhase5PersonalStats() {
        WasteManager wm = new WasteManager();
        DonationManager dm = new DonationManager();
        try {
            List<WasteRecord> waste = wm.getMyWasteRecords();
            List<Donation> requests = dm.getMyRequests();
            long pending = requests.stream().filter(d -> d.getDonationStatus() == DonationStatus.REQUESTED).count();

            if (myWasteRecordsLabel != null) myWasteRecordsLabel.setText(String.valueOf(waste.size()));
            if (myWastedQtyLabel != null) myWastedQtyLabel.setText(String.valueOf(wm.getTotalWastedQuantity(waste)));
            if (myWasteLossLabel != null) myWasteLossLabel.setText("$" + wm.getTotalEstimatedLoss(waste).toPlainString());
            if (myRequestsCountLabel != null) myRequestsCountLabel.setText(String.valueOf(requests.size()));
            if (myPendingRequestsLabel != null) myPendingRequestsLabel.setText(String.valueOf(pending));
        } catch (Exception ignored) {
        } finally {
            wm.closeConnection();
            dm.closeConnection();
        }
    }

    private void updatePhase6PersonalStats(List<FoodItem> foodList) {
        RecipeSuggestionEngine engine = new RecipeSuggestionEngine();
        ShoppingListManager slm = new ShoppingListManager();
        try {
            List<RecipeSuggestion> suggestions = engine.getScoredSuggestions();
            long highMatch = suggestions.stream().filter(s -> s.getMatchPercentage() >= 70.0).count();
            long nearExpiry = foodList.stream()
                    .filter(f -> ExpiryChecker.isUrgent(f) || ExpiryChecker.isExpiringSoon(f))
                    .count();

            ShoppingList list = slm.getOrCreateMyShoppingList();
            long purchased = list.getItems().stream().filter(ShoppingListItem::isPurchased).count();
            long pending = list.getItems().size() - purchased;

            if (myRecipeSuggestionsLabel != null) myRecipeSuggestionsLabel.setText(String.valueOf(suggestions.size()));
            if (myHighMatchRecipesLabel != null) myHighMatchRecipesLabel.setText(String.valueOf(highMatch));
            if (myNearExpiryIngredientsLabel != null) myNearExpiryIngredientsLabel.setText(String.valueOf(nearExpiry));
            if (myPendingShoppingLabel != null) myPendingShoppingLabel.setText(String.valueOf(pending));
            if (myPurchasedShoppingLabel != null) myPurchasedShoppingLabel.setText(String.valueOf(purchased));
        } catch (Exception ignored) {
        } finally {
            engine.closeConnection();
            slm.closeConnection();
        }
    }

    private void updateMetricsAndCharts(List<FoodItem> foodList) {
        int total = foodList.size();
        int available = 0;
        int availableQty = 0;
        int usedQty = 0;
        int wastedQty = 0;
        int totalQuantity = 0;
        int fresh = 0;
        int expiringSoon = 0;
        int urgent = 0;
        int expired = 0;

        Map<String, Integer> categoryData = new TreeMap<>();

        for (FoodItem food : foodList) {
            int qty = food.getQuantity();
            totalQuantity += qty;

            String status = food.getStatus() != null ? food.getStatus() : "";
            if ("Available".equalsIgnoreCase(status)) {
                available++;
                availableQty += qty;
            } else if ("Used".equalsIgnoreCase(status)) {
                usedQty += qty;
            } else if ("Wasted".equalsIgnoreCase(status)) {
                wastedQty += qty;
            }

            String category = food.getCategory();
            if (category == null || category.trim().isEmpty()) {
                category = "Other";
            }
            categoryData.put(category, categoryData.getOrDefault(category, 0) + qty);

            ExpiryStatus expStatus = ExpiryChecker.getExpiryStatus(food);
            switch (expStatus) {
                case FRESH -> fresh++;
                case EXPIRING_SOON -> expiringSoon++;
                case URGENT -> urgent++;
                case EXPIRED -> expired++;
            }
        }

        double utilization = totalQuantity > 0 ? (usedQty * 100.0) / totalQuantity : 0.0;
        int utilizationRounded = (int) Math.round(utilization);

        AnimationHelper.playCountUp(totalRecordsLabel, total, "");
        AnimationHelper.playCountUp(availableCountLabel, available, "");
        AnimationHelper.playCountUp(freshCountLabel, fresh, "");
        AnimationHelper.playCountUp(expiringSoonCountLabel, expiringSoon, "");
        AnimationHelper.playCountUp(urgentCountLabel, urgent, "");
        AnimationHelper.playCountUp(expiredCountLabel, expired, "");

        impactValueLabel.setText(usedQty + " Units of Food Utilized");
        utilizationLabel.setText("Utilization: " + utilizationRounded + "%");
        AnimationHelper.animateProgress(utilizationProgress, utilization / 100.0);

        usageBarChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Quantity");
        series.getData().add(new XYChart.Data<>("Available", availableQty));
        series.getData().add(new XYChart.Data<>("Used", usedQty));
        series.getData().add(new XYChart.Data<>("Wasted", wastedQty));
        usageBarChart.getData().add(series);

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        if (categoryData.isEmpty()) {
            pieData.add(new PieChart.Data("No Data", 1));
        } else {
            for (Map.Entry<String, Integer> entry : categoryData.entrySet()) {
                pieData.add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
            }
        }
        categoryPieChart.setData(pieData);
    }

    private void updateRecentActivity(List<FoodItem> foodList) {
        recentActivityBox.getChildren().clear();
        if (foodList.isEmpty()) {
            Label empty = new Label("No personal inventory activity recorded yet.");
            empty.getStyleClass().add("page-subtitle");
            recentActivityBox.getChildren().add(empty);
            return;
        }
        int start = Math.max(0, foodList.size() - 4);
        for (int i = foodList.size() - 1; i >= start; i--) {
            FoodItem item = foodList.get(i);
            HBox row = new HBox(10);
            row.getStyleClass().add("activity-row");
            row.setAlignment(Pos.CENTER_LEFT);

            HBox iconName = FoodIconHelper.createFoodNameCell(item.getName(), item.getCategory(), item.getIcon());
            Label meta = new Label(item.getQuantity() + " " + item.getUnit() + " • Exp: " + item.getExpiryDate());
            meta.getStyleClass().add("page-subtitle");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label statusPill = new Label(item.getStatus());
            if ("Available".equalsIgnoreCase(item.getStatus())) {
                statusPill.getStyleClass().add("pill-available");
            } else if ("Used".equalsIgnoreCase(item.getStatus())) {
                statusPill.getStyleClass().add("pill-used");
            } else {
                statusPill.getStyleClass().add("pill-wasted");
            }

            row.getChildren().addAll(new VBox(2, iconName, meta), spacer, statusPill);
            recentActivityBox.getChildren().add(row);
        }
    }

    private void updateExpiryAlerts(List<FoodItem> foodList) {
        expiryAlertsBox.getChildren().clear();
        int count = 0;

        for (FoodItem item : foodList) {
            ExpiryStatus st = ExpiryChecker.getExpiryStatus(item);
            if (st != ExpiryStatus.FRESH) {
                long days = ExpiryChecker.getDaysRemaining(item);
                HBox row = new HBox(10);
                row.getStyleClass().add("activity-row");
                row.setAlignment(Pos.CENTER_LEFT);

                HBox iconName = FoodIconHelper.createFoodNameCell(item.getName(), item.getCategory(), item.getIcon());
                String desc = days < 0 ? "Expired " + Math.abs(days) + " day(s) ago"
                        : (days == 0 ? "Expires today" : "Expires in " + days + " day(s)");
                Label sub = new Label(desc);
                sub.getStyleClass().add("page-subtitle");

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                Label pill = new Label(ExpiryChecker.getExpiryLabel(item));
                pill.getStyleClass().add(switch (st) {
                    case EXPIRED -> "pill-expired";
                    case URGENT -> "pill-urgent";
                    case EXPIRING_SOON -> "pill-soon";
                    case FRESH -> "pill-available";
                });

                row.getChildren().addAll(new VBox(2, iconName, sub), spacer, pill);
                expiryAlertsBox.getChildren().add(row);
                count++;
                if (count >= 4) {
                    break;
                }
            }
        }

        if (count == 0) {
            Label empty = new Label("All your food items are Fresh (> 7 days).");
            empty.getStyleClass().add("page-subtitle");
            expiryAlertsBox.getChildren().add(empty);
        }
    }

    @FXML private void handleQuickAdd() { if (parentDashboard != null) parentDashboard.openAddFood(); }
    @FXML private void handleQuickView() { if (parentDashboard != null) parentDashboard.openInventory(); }
    @FXML private void handleQuickWaste() { if (parentDashboard != null) parentDashboard.openWasteTracking(); }
    @FXML private void handleQuickDonate() { if (parentDashboard != null) parentDashboard.openDonation(); }
    @FXML private void handleQuickRecipes() { if (parentDashboard != null) parentDashboard.openRecipes(); }
    @FXML private void handleOpenExpiry() { if (parentDashboard != null) parentDashboard.openExpiry(); }

    @FXML
    private void showExpiredDetails() {
        StringBuilder sb = new StringBuilder();
        for (FoodItem food : cachedFoodList) {
            if (ExpiryChecker.isExpired(food)) {
                long daysLeft = ExpiryChecker.getDaysRemaining(food);
                sb.append(food.getName())
                        .append(" | Expired: ").append(food.getExpiryDate())
                        .append(" (").append(Math.abs(daysLeft)).append(" days ago)\n");
            }
        }
        AlertHelper.showInfo("Expired Food Items", sb.length() == 0 ? "No expired food items found." : sb.toString());
    }

    @FXML
    private void showExpiringSoonDetails() {
        StringBuilder sb = new StringBuilder();
        for (FoodItem food : cachedFoodList) {
            if (ExpiryChecker.isExpiringSoon(food) || ExpiryChecker.isUrgent(food)) {
                long daysLeft = ExpiryChecker.getDaysRemaining(food);
                sb.append(food.getName())
                        .append(" | ").append(ExpiryChecker.getExpiryLabel(food))
                        .append(" (").append(daysLeft).append(" days left)\n");
            }
        }
        AlertHelper.showInfo("Expiring Within 7 Days", sb.length() == 0 ? "No food items expiring within 7 days." : sb.toString());
    }
}
