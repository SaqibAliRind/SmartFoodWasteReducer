package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.FoodCondition;
import com.smartfoodwaste.model.FoodConstants;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.NotificationHelper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class DonationFormController implements DashboardChildController {

    @FXML private VBox donorCreateBox;
    @FXML private ComboBox<FoodItem> foodItemCombo;
    @FXML private Label availableQtyLabel;
    @FXML private TextField quantityField;
    @FXML private TextField pickupLocationField;
    @FXML private TextField notesField;

    @FXML private VBox userBrowseBox;
    @FXML private TableView<Donation> availableDonationsTable;
    @FXML private TableColumn<Donation, String> colAvailId;
    @FXML private TableColumn<Donation, String> colAvailFood;
    @FXML private TableColumn<Donation, Integer> colAvailQty;
    @FXML private TableColumn<Donation, String> colAvailUnit;
    @FXML private TableColumn<Donation, String> colAvailDonor;
    @FXML private TableColumn<Donation, String> colAvailPickup;
    @FXML private TableColumn<Donation, String> colAvailDate;
    @FXML private TextField requestQtyField;
    @FXML private TextField requestNotesField;

    private DashboardController parentDashboard;

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        boolean isRegular = UserSession.isRegularUser();
        donorCreateBox.setVisible(!isRegular);
        donorCreateBox.setManaged(!isRegular);
        userBrowseBox.setVisible(isRegular || UserSession.isAdmin());
        userBrowseBox.setManaged(isRegular || UserSession.isAdmin());

        setupFoodCombo();
        setupAvailableTable();
        loadData();
        AnimationHelper.playEntrance(isRegular ? userBrowseBox : donorCreateBox);
    }

    private void setupFoodCombo() {
        foodItemCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(FoodItem item) {
                if (item == null) return "";
                return item.getId() + " - " + item.getName() + " (" + item.getUnreservedQuantity() + " " + item.getUnit() + " free)";
            }

            @Override
            public FoodItem fromString(String s) {
                return null;
            }
        });
        foodItemCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null) {
                availableQtyLabel.setText("Select an item to view available stock");
            } else {
                availableQtyLabel.setText(newVal.getUnreservedQuantity() + " " + newVal.getUnit()
                        + " unreserved (Reserved: " + newVal.getReservedQuantity() + ")");
            }
        });
    }

    private void setupAvailableTable() {
        colAvailId.setCellValueFactory(new PropertyValueFactory<>("donationId"));
        colAvailFood.setCellValueFactory(new PropertyValueFactory<>("foodName"));
        colAvailQty.setCellValueFactory(new PropertyValueFactory<>("donationQuantity"));
        colAvailUnit.setCellValueFactory(new PropertyValueFactory<>("unit"));
        colAvailDonor.setCellValueFactory(new PropertyValueFactory<>("donorName"));
        colAvailPickup.setCellValueFactory(new PropertyValueFactory<>("pickupLocation"));
        colAvailDate.setCellValueFactory(new PropertyValueFactory<>("donationDate"));

        availableDonationsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                requestQtyField.setText(String.valueOf(n.getDonationQuantity()));
            }
        });
    }

    private void loadData() {
        if (!UserSession.isLoggedIn()) return;

        if (!UserSession.isRegularUser()) {
            FoodManager foodManager = new FoodManager();
            try {
                List<FoodItem> items = UserSession.isAdmin()
                        ? foodManager.getAllFood().stream().filter(f -> f.getUnreservedQuantity() > 0).toList()
                        : foodManager.getOwnedFoodForDonor(UserSession.getCurrentUser().getUsername());
                foodItemCombo.setItems(FXCollections.observableArrayList(items));
            } catch (Exception ex) {
                AlertHelper.showError("Inventory Error", ex.getMessage());
            } finally {
                foodManager.closeConnection();
            }
        }

        if (UserSession.isRegularUser() || UserSession.isAdmin()) {
            DonationManager dm = new DonationManager();
            try {
                availableDonationsTable.setItems(FXCollections.observableArrayList(dm.getAvailableDonations()));
            } catch (Exception ex) {
                AlertHelper.showError("Donations Error", ex.getMessage());
            } finally {
                dm.closeConnection();
            }
        }
    }

    @FXML
    private void handleRegisterSurplus() {
        Dialog<FoodItem> dialog = new Dialog<>();
        dialog.setTitle("Register Surplus Food");
        dialog.setHeaderText("Add a surplus food item to your donor inventory");
        ButtonType saveBtn = new ButtonType("Save & Select", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Fresh Rice");
        ComboBox<String> categoryBox = new ComboBox<>(FXCollections.observableArrayList(FoodConstants.CATEGORIES));
        categoryBox.setValue("Grains");
        TextField qtyField = new TextField("5");
        ComboBox<String> unitBox = new ComboBox<>(FXCollections.observableArrayList(FoodConstants.UNITS));
        unitBox.setValue("kg");
        DatePicker expiryPicker = new DatePicker(LocalDate.now().plusDays(5));

        grid.add(new Label("Food Name *"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Category *"), 0, 1);
        grid.add(categoryBox, 1, 1);
        grid.add(new Label("Quantity *"), 0, 2);
        grid.add(qtyField, 1, 2);
        grid.add(new Label("Unit *"), 0, 3);
        grid.add(unitBox, 1, 3);
        grid.add(new Label("Expiry Date *"), 0, 4);
        grid.add(expiryPicker, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> {
            if (btn != saveBtn) return null;
            int q = Integer.parseInt(qtyField.getText().trim());
            FoodItem item = new FoodItem(
                    null, null, nameField.getText().trim(), categoryBox.getValue(), q,
                    unitBox.getValue(), LocalDate.now(), expiryPicker.getValue().toString(),
                    "Pantry", FoodCondition.FRESH, BigDecimal.ZERO, "Surplus for donation",
                    UserSession.getCurrentUser().getUsername(), null, null, "Available", null
            );
            FoodManager fm = new FoodManager();
            try {
                return fm.addDonorSurplusFood(item);
            } finally {
                fm.closeConnection();
            }
        });

        try {
            Optional<FoodItem> result = dialog.showAndWait();
            result.ifPresent(saved -> {
                loadData();
                foodItemCombo.getItems().stream()
                        .filter(i -> saved.getId().equals(i.getId()))
                        .findFirst()
                        .ifPresent(foodItemCombo::setValue);
            });
        } catch (Exception ex) {
            AlertHelper.showError("Registration Error", ex.getMessage());
        }
    }

    @FXML
    private void handleSubmitDonation() {
        FoodItem selected = foodItemCombo.getValue();
        if (selected == null) {
            AlertHelper.showWarning("Validation", "Please select a food item from your inventory.");
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(quantityField.getText().trim());
        } catch (NumberFormatException ex) {
            AlertHelper.showWarning("Validation", "Donation quantity must be a valid whole number.");
            return;
        }

        DonationManager dm = new DonationManager();
        try {
            Donation created = dm.createDonation(
                    selected.getId(),
                    qty,
                    pickupLocationField.getText(),
                    notesField.getText()
            );
            AlertHelper.showInfo("Donation Published",
                    "Donation " + created.getDonationId() + " published (" + qty + " " + created.getUnit() + " reserved).");
            handleClear();
            loadData();
            if (parentDashboard != null) parentDashboard.refreshNotifications();
        } catch (Exception ex) {
            AlertHelper.showError("Donation Failed", ex.getMessage());
        } finally {
            dm.closeConnection();
        }
    }

    @FXML
    private void handleRequestDonation() {
        Donation selected = availableDonationsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select an available donation from the table.");
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(requestQtyField.getText().trim());
        } catch (NumberFormatException ex) {
            AlertHelper.showWarning("Validation", "Request quantity must be a valid whole number.");
            return;
        }

        DonationManager dm = new DonationManager();
        try {
            Donation updated = dm.requestDonation(selected.getDonationId(), qty, requestNotesField.getText());
            NotificationHelper.notifyDonationEvent(
                    "REQ|" + updated.getDonationId(),
                    "Donation Requested",
                    "Request submitted for " + updated.getFoodName() + " (" + updated.getDonationId() + ")."
            );
            AlertHelper.showInfo("Request Sent", "Your request for " + updated.getFoodName() + " has been sent to the donor.");
            requestQtyField.clear();
            requestNotesField.clear();
            loadData();
            if (parentDashboard != null) parentDashboard.refreshNotifications();
        } catch (Exception ex) {
            AlertHelper.showError("Request Failed", ex.getMessage());
        } finally {
            dm.closeConnection();
        }
    }

    @FXML
    private void handleRefresh() {
        loadData();
    }

    @FXML
    private void handleClear() {
        foodItemCombo.setValue(null);
        quantityField.clear();
        pickupLocationField.clear();
        notesField.clear();
    }
}
