package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class ExpiryTrackingController {

    public record ExpiryRow(
            String name,
            String category,
            int quantity,
            String expiryDate,
            long daysLeft,
            String expiryStatus,
            String stockAlert
    ) {}

    @FXML private Label expiredCountLabel;
    @FXML private Label todayCountLabel;
    @FXML private Label within7DaysLabel;
    @FXML private Label lowStockCountLabel;
    @FXML private ComboBox<String> filterCombo;

    @FXML private TableView<ExpiryRow> expiryTable;
    @FXML private TableColumn<ExpiryRow, String> colName;
    @FXML private TableColumn<ExpiryRow, String> colCategory;
    @FXML private TableColumn<ExpiryRow, Number> colQuantity;
    @FXML private TableColumn<ExpiryRow, String> colExpiryDate;
    @FXML private TableColumn<ExpiryRow, Number> colDaysLeft;
    @FXML private TableColumn<ExpiryRow, String> colExpiryStatus;
    @FXML private TableColumn<ExpiryRow, String> colStockAlert;

    private final ObservableList<ExpiryRow> masterRows = FXCollections.observableArrayList();
    private FilteredList<ExpiryRow> filteredRows;

    @FXML
    public void initialize() {
        filterCombo.setItems(FXCollections.observableArrayList(
                "All Items", "Expired", "Expires Today", "Expiring Within 7 Days", "Low Stock (≤ 5)", "Safe to Use"
        ));
        filterCombo.setValue("All Items");

        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().category()));
        colQuantity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().quantity()));
        colExpiryDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().expiryDate()));
        colDaysLeft.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().daysLeft()));
        colExpiryStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().expiryStatus()));
        colStockAlert.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().stockAlert()));

        colName.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                if (empty || name == null || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                ExpiryRow row = getTableRow().getItem();
                setGraphic(FoodIconHelper.createFoodNameCell(name, row.category()));
                setText(null);
            }
        });

        colExpiryStatus.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(status);
                badge.getStyleClass().removeAll("pill-expired", "pill-soon", "pill-safe");
                if ("EXPIRED!".equals(status)) {
                    badge.getStyleClass().add("pill-expired");
                } else if ("Expires Today!".equals(status) || "Expires Soon!".equals(status)) {
                    badge.getStyleClass().add("pill-soon");
                } else {
                    badge.getStyleClass().add("pill-safe");
                }
                setGraphic(badge);
                setText(null);
            }
        });

        colStockAlert.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String alert, boolean empty) {
                super.updateItem(alert, empty);
                if (empty || alert == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(alert);
                badge.getStyleClass().removeAll("pill-soon", "pill-safe");
                badge.getStyleClass().add("Low Stock".equals(alert) ? "pill-soon" : "pill-safe");
                setGraphic(badge);
                setText(null);
            }
        });

        filteredRows = new FilteredList<>(masterRows, r -> true);
        filterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilter());

        SortedList<ExpiryRow> sorted = new SortedList<>(filteredRows);
        sorted.comparatorProperty().bind(expiryTable.comparatorProperty());
        expiryTable.setItems(sorted);

        loadExpiryData();
    }

    @FXML
    public void loadExpiryData() {
        masterRows.clear();
        int expired = 0;
        int todayCount = 0;
        int within7Days = 0;
        int lowStock = 0;

        FoodManager manager = null;
        try {
            manager = new FoodManager();
            List<FoodItem> list = manager.getAllFood();
            LocalDate today = LocalDate.now();

            for (FoodItem food : list) {
                LocalDate expiry = LocalDate.parse(food.getExpiryDate());
                long daysLeft = ChronoUnit.DAYS.between(today, expiry);

                String expiryStatus;
                if (daysLeft < 0) {
                    expiryStatus = "EXPIRED!";
                    expired++;
                } else if (daysLeft == 0) {
                    expiryStatus = "Expires Today!";
                    todayCount++;
                    within7Days++;
                } else if (daysLeft <= 7) {
                    expiryStatus = "Expires Soon!";
                    within7Days++;
                } else {
                    expiryStatus = "Safe to Use";
                }

                String stockAlert = food.getQuantity() <= 5 ? "Low Stock" : "Normal";
                if (food.getQuantity() <= 5) {
                    lowStock++;
                }

                masterRows.add(new ExpiryRow(
                        food.getName(),
                        food.getCategory(),
                        food.getQuantity(),
                        food.getExpiryDate(),
                        daysLeft,
                        expiryStatus,
                        stockAlert
                ));
            }

            expiredCountLabel.setText(String.valueOf(expired));
            todayCountLabel.setText(String.valueOf(todayCount));
            within7DaysLabel.setText(String.valueOf(within7Days));
            lowStockCountLabel.setText(String.valueOf(lowStock));
            applyFilter();
            AnimationHelper.playEntrance(expiryTable);

        } catch (Exception ex) {
            AlertHelper.showError("Expiry Tracking Error", "Unable to load expiry data: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private void applyFilter() {
        String selected = filterCombo.getValue();
        filteredRows.setPredicate(row -> {
            if (selected == null || "All Items".equals(selected)) {
                return true;
            }
            return switch (selected) {
                case "Expired" -> row.daysLeft() < 0;
                case "Expires Today" -> row.daysLeft() == 0;
                case "Expiring Within 7 Days" -> row.daysLeft() >= 0 && row.daysLeft() <= 7;
                case "Low Stock (≤ 5)" -> row.quantity() <= 5;
                case "Safe to Use" -> row.daysLeft() > 7;
                default -> true;
            };
        });
    }
}
