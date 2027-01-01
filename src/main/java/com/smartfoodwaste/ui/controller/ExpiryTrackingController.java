package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.service.ExpiryChecker;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.FoodIconHelper;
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

import java.util.Comparator;
import java.util.List;

public class ExpiryTrackingController {

    public record ExpiryRow(
            String name,
            String category,
            String icon,
            String qtyUnit,
            String storageLocation,
            String expiryDate,
            long daysLeft,
            ExpiryStatus status,
            String statusLabel
    ) {}

    @FXML private Label freshCountLabel;
    @FXML private Label soonCountLabel;
    @FXML private Label urgentCountLabel;
    @FXML private Label expiredCountLabel;
    @FXML private ComboBox<String> filterCombo;

    @FXML private TableView<ExpiryRow> expiryTable;
    @FXML private TableColumn<ExpiryRow, String> colName;
    @FXML private TableColumn<ExpiryRow, String> colQtyUnit;
    @FXML private TableColumn<ExpiryRow, String> colStorage;
    @FXML private TableColumn<ExpiryRow, String> colExpiryDate;
    @FXML private TableColumn<ExpiryRow, Number> colDaysLeft;
    @FXML private TableColumn<ExpiryRow, String> colExpiryStatus;

    private final ObservableList<ExpiryRow> masterRows = FXCollections.observableArrayList();
    private FilteredList<ExpiryRow> filteredRows;

    @FXML
    public void initialize() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot access Expiry Tracking.");
            return;
        }

        filterCombo.setItems(FXCollections.observableArrayList(
                "All Items", "Expired", "Urgent", "Expiring Soon", "Fresh"
        ));
        filterCombo.setValue("All Items");

        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        colQtyUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().qtyUnit()));
        colStorage.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().storageLocation()));
        colExpiryDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().expiryDate()));
        colDaysLeft.setCellValueFactory(c -> new SimpleLongProperty(c.getValue().daysLeft()));
        colExpiryStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().statusLabel()));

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
                setGraphic(FoodIconHelper.createFoodNameCell(name, row.category(), row.icon()));
                setText(null);
            }
        });

        colExpiryStatus.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String label, boolean empty) {
                super.updateItem(label, empty);
                if (empty || label == null || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                ExpiryStatus st = getTableRow().getItem().status();
                badge.setText(label);
                badge.getStyleClass().removeAll("pill-available", "pill-soon", "pill-urgent", "pill-expired");
                switch (st) {
                    case FRESH -> badge.getStyleClass().add("pill-available");
                    case EXPIRING_SOON -> badge.getStyleClass().add("pill-soon");
                    case URGENT -> badge.getStyleClass().add("pill-urgent");
                    case EXPIRED -> badge.getStyleClass().add("pill-expired");
                }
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
        int fresh = 0;
        int soon = 0;
        int urgent = 0;
        int expired = 0;

        FoodManager manager = null;
        try {
            manager = new FoodManager();
            List<FoodItem> list = manager.getAllFood();

            for (FoodItem food : list) {
                long daysLeft = ExpiryChecker.getDaysRemaining(food);
                ExpiryStatus status = ExpiryChecker.getExpiryStatus(food);
                String label = ExpiryChecker.getExpiryLabel(food);

                switch (status) {
                    case FRESH -> fresh++;
                    case EXPIRING_SOON -> soon++;
                    case URGENT -> urgent++;
                    case EXPIRED -> expired++;
                }

                masterRows.add(new ExpiryRow(
                        food.getName(),
                        food.getCategory(),
                        food.getIcon(),
                        food.getQuantity() + " " + food.getUnit(),
                        food.getStorageLocation(),
                        food.getExpiryDate(),
                        daysLeft,
                        status,
                        label
                ));
            }

            masterRows.sort(Comparator.comparingLong(ExpiryRow::daysLeft));

            AnimationHelper.playCountUp(freshCountLabel, fresh, "");
            AnimationHelper.playCountUp(soonCountLabel, soon, "");
            AnimationHelper.playCountUp(urgentCountLabel, urgent, "");
            AnimationHelper.playCountUp(expiredCountLabel, expired, "");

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
            return row.status().getDisplayName().equalsIgnoreCase(selected);
        });
    }
}
