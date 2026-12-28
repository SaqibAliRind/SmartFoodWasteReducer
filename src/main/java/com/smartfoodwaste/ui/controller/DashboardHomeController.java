package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class DashboardHomeController {

    @FXML private Button quickAddButton;
    @FXML private Label totalRecordsLabel;
    @FXML private Label availableCountLabel;
    @FXML private Label usedCountLabel;
    @FXML private Label wastedCountLabel;
    @FXML private Label totalQuantityLabel;
    @FXML private Label expiredCountLabel;
    @FXML private Label expiringSoonCountLabel;
    @FXML private Label lowStockCountLabel;
    @FXML private Label todayExpiryBannerLabel;

    @FXML private Label impactValueLabel;
    @FXML private Label utilizationLabel;
    @FXML private ProgressBar utilizationProgress;

    @FXML private TableView<FoodItem> recentTable;
    @FXML private TableColumn<FoodItem, String> colId;
    @FXML private TableColumn<FoodItem, String> colName;
    @FXML private TableColumn<FoodItem, String> colCategory;
    @FXML private TableColumn<FoodItem, Number> colQuantity;
    @FXML private TableColumn<FoodItem, String> colExpiry;
    @FXML private TableColumn<FoodItem, String> colStatus;

    private DashboardController parentDashboard;
    private List<FoodItem> cachedFoodList = new ArrayList<>();

    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        quickAddButton.setDisable(!UserSession.isAdmin());

        colId.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getId()));
        colName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        colCategory.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCategory()));
        colQuantity.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getQuantity()));
        colExpiry.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getExpiryDate()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));

        refreshData();
    }

    @FXML
    public void refreshData() {
        FoodManager manager = null;
        try {
            manager = new FoodManager();
            cachedFoodList = manager.getAllFood();
            updateMetrics(cachedFoodList);
            updateRecentTable(cachedFoodList);
        } catch (Exception ex) {
            AlertHelper.showError("Dashboard Error", "Failed to load MongoDB statistics: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private void updateMetrics(List<FoodItem> foodList) {
        int total = foodList.size();
        int available = 0;
        int used = 0;
        int wasted = 0;
        int totalQuantity = 0;
        int savedQuantity = 0;
        int expired = 0;
        int expiringToday = 0;
        int expiringSoon = 0;
        int lowStock = 0;

        LocalDate today = LocalDate.now();

        for (FoodItem food : foodList) {
            int qty = food.getQuantity();
            totalQuantity += qty;

            String status = food.getStatus() != null ? food.getStatus() : "";
            if ("Available".equalsIgnoreCase(status)) {
                available++;
            } else if ("Used".equalsIgnoreCase(status)) {
                used++;
                savedQuantity += qty;
            } else if ("Wasted".equalsIgnoreCase(status)) {
                wasted++;
            }

            if (qty <= 5) {
                lowStock++;
            }

            try {
                LocalDate expiry = LocalDate.parse(food.getExpiryDate());
                long daysLeft = ChronoUnit.DAYS.between(today, expiry);
                if (daysLeft < 0) {
                    expired++;
                } else {
                    if (daysLeft == 0) {
                        expiringToday++;
                    }
                    if (daysLeft <= 7) {
                        expiringSoon++;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        double utilization = totalQuantity > 0 ? (savedQuantity * 100.0) / totalQuantity : 0.0;
        int utilizationRounded = (int) Math.round(utilization);

        totalRecordsLabel.setText(String.valueOf(total));
        availableCountLabel.setText(String.valueOf(available));
        usedCountLabel.setText(String.valueOf(used));
        wastedCountLabel.setText(String.valueOf(wasted));
        totalQuantityLabel.setText(String.valueOf(totalQuantity));
        expiredCountLabel.setText(String.valueOf(expired));
        expiringSoonCountLabel.setText(String.valueOf(expiringSoon));
        lowStockCountLabel.setText(String.valueOf(lowStock));
        todayExpiryBannerLabel.setText("⚠ Expires Today: " + expiringToday + " (Click for details)");

        impactValueLabel.setText(savedQuantity + " Units of Food Utilized");
        utilizationLabel.setText("Utilization: " + utilizationRounded + "%");
        utilizationProgress.setProgress(utilization / 100.0);
    }

    private void updateRecentTable(List<FoodItem> foodList) {
        int start = Math.max(0, foodList.size() - 5);
        List<FoodItem> recent = foodList.subList(start, foodList.size());
        recentTable.setItems(FXCollections.observableArrayList(recent));
    }

    @FXML
    private void handleQuickAdd() {
        if (parentDashboard != null) {
            parentDashboard.openAddFood();
        }
    }

    @FXML
    private void handleQuickView() {
        if (parentDashboard != null) {
            parentDashboard.openInventory();
        }
    }

    @FXML
    private void showExpiredDetails() {
        StringBuilder sb = new StringBuilder();
        LocalDate today = LocalDate.now();
        for (FoodItem food : cachedFoodList) {
            try {
                long daysLeft = ChronoUnit.DAYS.between(today, LocalDate.parse(food.getExpiryDate()));
                if (daysLeft < 0) {
                    sb.append(food.getName())
                            .append(" | Expired: ").append(food.getExpiryDate())
                            .append(" (").append(Math.abs(daysLeft)).append(" days ago)\n");
                }
            } catch (Exception ignored) {
            }
        }
        AlertHelper.showInfo("Expired Food Items", sb.length() == 0 ? "No expired food items found." : sb.toString());
    }

    @FXML
    private void showTodayExpiryDetails() {
        StringBuilder sb = new StringBuilder();
        LocalDate today = LocalDate.now();
        for (FoodItem food : cachedFoodList) {
            try {
                if (LocalDate.parse(food.getExpiryDate()).equals(today)) {
                    sb.append(food.getName()).append(" | Qty: ").append(food.getQuantity()).append("\n");
                }
            } catch (Exception ignored) {
            }
        }
        AlertHelper.showInfo("Expiring Today", sb.length() == 0 ? "No food items expiring today." : sb.toString());
    }

    @FXML
    private void showExpiringSoonDetails() {
        StringBuilder sb = new StringBuilder();
        LocalDate today = LocalDate.now();
        for (FoodItem food : cachedFoodList) {
            try {
                long daysLeft = ChronoUnit.DAYS.between(today, LocalDate.parse(food.getExpiryDate()));
                if (daysLeft >= 0 && daysLeft <= 7) {
                    sb.append(food.getName())
                            .append(" | Expiry: ").append(food.getExpiryDate())
                            .append(" (").append(daysLeft).append(" days left)\n");
                }
            } catch (Exception ignored) {
            }
        }
        AlertHelper.showInfo("Expiring Within 7 Days", sb.length() == 0 ? "No food items expiring within 7 days." : sb.toString());
    }

    @FXML
    private void showLowStockDetails() {
        StringBuilder sb = new StringBuilder();
        for (FoodItem food : cachedFoodList) {
            if (food.getQuantity() <= 5) {
                sb.append(food.getName()).append(" | Quantity: ").append(food.getQuantity()).append("\n");
            }
        }
        AlertHelper.showInfo("Low Stock Items (≤ 5)", sb.length() == 0 ? "No low stock items found." : sb.toString());
    }
}
