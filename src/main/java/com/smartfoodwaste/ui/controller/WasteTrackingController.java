package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.manager.WasteManager;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.WasteReason;
import com.smartfoodwaste.model.WasteRecord;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class WasteTrackingController implements DashboardChildController {

    @FXML private Label totalRecordsLabel;
    @FXML private Label totalWastedQtyLabel;
    @FXML private Label totalLossLabel;
    @FXML private Label topReasonLabel;
    @FXML private Label lossPreviewLabel;

    @FXML private VBox recordWasteCard;
    @FXML private ComboBox<FoodItem> foodItemCombo;
    @FXML private TextField wastedQtyField;
    @FXML private ComboBox<WasteReason> reasonCombo;
    @FXML private TextField notesField;

    @FXML private ComboBox<String> userFilterCombo;
    @FXML private ComboBox<String> reasonFilterCombo;
    @FXML private TableView<WasteRecord> wasteTable;
    @FXML private TableColumn<WasteRecord, String> colWasteId;
    @FXML private TableColumn<WasteRecord, String> colFoodName;
    @FXML private TableColumn<WasteRecord, Integer> colQty;
    @FXML private TableColumn<WasteRecord, String> colUnit;
    @FXML private TableColumn<WasteRecord, String> colReason;
    @FXML private TableColumn<WasteRecord, String> colLoss;
    @FXML private TableColumn<WasteRecord, String> colOwner;
    @FXML private TableColumn<WasteRecord, String> colDate;
    @FXML private TableColumn<WasteRecord, String> colNotes;

    private final ObservableList<WasteRecord> allRecords = FXCollections.observableArrayList();
    private DashboardController parentDashboard;

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        if (UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot access waste tracking.");
            recordWasteCard.setDisable(true);
            return;
        }

        reasonCombo.setItems(FXCollections.observableArrayList(WasteReason.values()));
        reasonCombo.setValue(WasteReason.EXPIRED);

        boolean isAdmin = UserSession.isAdmin();
        userFilterCombo.setVisible(isAdmin);
        userFilterCombo.setManaged(isAdmin);
        colOwner.setVisible(isAdmin);

        reasonFilterCombo.getItems().add("All");
        for (WasteReason r : WasteReason.values()) {
            reasonFilterCombo.getItems().add(r.getDisplayName());
        }
        reasonFilterCombo.setValue("All");

        userFilterCombo.valueProperty().addListener((o, ov, nv) -> applyFilters());
        reasonFilterCombo.valueProperty().addListener((o, ov, nv) -> applyFilters());

        setupComboAndPreview();
        setupTable();
        loadData();
        AnimationHelper.playEntrance(recordWasteCard);
    }

    private void setupComboAndPreview() {
        foodItemCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(FoodItem item) {
                if (item == null) return "";
                return item.getId() + " - " + item.getName() + " (" + item.getUnreservedQuantity() + " " + item.getUnit() + " unreserved)";
            }

            @Override
            public FoodItem fromString(String s) {
                return null;
            }
        });

        Runnable updatePreview = () -> {
            FoodItem item = foodItemCombo.getValue();
            int qty = 0;
            try {
                qty = Integer.parseInt(wastedQtyField.getText().trim());
            } catch (Exception ignored) {
            }
            if (item == null || qty <= 0) {
                lossPreviewLabel.setText("Estimated Loss: $0.00");
            } else {
                BigDecimal loss = WasteRecord.calculateEstimatedLoss(item.getPurchasePrice(), qty);
                lossPreviewLabel.setText("Estimated Loss: $" + loss.toPlainString());
            }
        };

        foodItemCombo.valueProperty().addListener((o, ov, nv) -> updatePreview.run());
        wastedQtyField.textProperty().addListener((o, ov, nv) -> updatePreview.run());
    }

    private void setupTable() {
        colWasteId.setCellValueFactory(new PropertyValueFactory<>("wasteId"));
        colFoodName.setCellValueFactory(new PropertyValueFactory<>("foodName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("wastedQuantity"));
        colUnit.setCellValueFactory(new PropertyValueFactory<>("unit"));
        colReason.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getWasteReason().getDisplayName()));
        colLoss.setCellValueFactory(cell -> new SimpleStringProperty("$" + cell.getValue().getEstimatedLoss().toPlainString()));
        colOwner.setCellValueFactory(new PropertyValueFactory<>("ownerUsername"));
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        colDate.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getRecordedAt() != null ? cell.getValue().getRecordedAt().format(fmt) : ""
        ));
        colNotes.setCellValueFactory(new PropertyValueFactory<>("notes"));
    }

    private void loadData() {
        FoodManager fm = new FoodManager();
        try {
            List<FoodItem> available = fm.getAllFood().stream()
                    .filter(f -> f.getUnreservedQuantity() > 0)
                    .toList();
            foodItemCombo.setItems(FXCollections.observableArrayList(available));
        } catch (Exception ex) {
            AlertHelper.showError("Inventory Error", ex.getMessage());
        } finally {
            fm.closeConnection();
        }

        WasteManager wm = new WasteManager();
        try {
            List<WasteRecord> records = UserSession.isAdmin() ? wm.getAllWasteRecords() : wm.getMyWasteRecords();
            allRecords.setAll(records);

            if (UserSession.isAdmin()) {
                List<String> users = records.stream()
                        .map(WasteRecord::getOwnerUsername)
                        .filter(u -> u != null && !u.isBlank())
                        .distinct()
                        .sorted()
                        .toList();
                userFilterCombo.getItems().setAll("All");
                userFilterCombo.getItems().addAll(users);
                if (userFilterCombo.getValue() == null) {
                    userFilterCombo.setValue("All");
                }
            }

            updateKpis(records, wm);
            applyFilters();
        } catch (Exception ex) {
            AlertHelper.showError("Waste History Error", ex.getMessage());
        } finally {
            wm.closeConnection();
        }
    }

    private void updateKpis(List<WasteRecord> records, WasteManager wm) {
        totalRecordsLabel.setText(String.valueOf(records.size()));
        totalWastedQtyLabel.setText(String.valueOf(wm.getTotalWastedQuantity(records)));
        totalLossLabel.setText("$" + wm.getTotalEstimatedLoss(records).toPlainString());
        Map<String, Integer> byReason = wm.getWasteQuantityByReason(records);
        String top = byReason.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("-");
        topReasonLabel.setText(top);
    }

    private void applyFilters() {
        String userFilter = userFilterCombo.getValue();
        String reasonFilter = reasonFilterCombo.getValue();

        List<WasteRecord> filtered = allRecords.stream().filter(r -> {
            boolean userMatch = !UserSession.isAdmin() || userFilter == null || "All".equals(userFilter)
                    || userFilter.equalsIgnoreCase(r.getOwnerUsername());
            boolean reasonMatch = reasonFilter == null || "All".equals(reasonFilter)
                    || r.getWasteReason().getDisplayName().equalsIgnoreCase(reasonFilter);
            return userMatch && reasonMatch;
        }).toList();

        wasteTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleRecordWaste() {
        FoodItem selected = foodItemCombo.getValue();
        if (selected == null) {
            AlertHelper.showWarning("Validation", "Please select a food item.");
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(wastedQtyField.getText().trim());
        } catch (NumberFormatException ex) {
            AlertHelper.showWarning("Validation", "Wasted quantity must be a valid whole number.");
            return;
        }

        WasteManager wm = new WasteManager();
        try {
            WasteRecord saved = wm.recordWaste(
                    selected.getId(),
                    qty,
                    reasonCombo.getValue(),
                    notesField.getText(),
                    UUID.randomUUID().toString()
            );
            AlertHelper.showInfo("Waste Recorded",
                    "Recorded " + saved.getWasteId() + " (" + qty + " " + saved.getUnit()
                            + ", Est. Loss: $" + saved.getEstimatedLoss().toPlainString() + ").");
            wastedQtyField.clear();
            notesField.clear();
            foodItemCombo.setValue(null);
            loadData();
            if (parentDashboard != null) parentDashboard.refreshNotifications();
        } catch (Exception ex) {
            AlertHelper.showError("Record Failed", ex.getMessage());
        } finally {
            wm.closeConnection();
        }
    }

    @FXML
    private void handleRefresh() {
        loadData();
    }
}
