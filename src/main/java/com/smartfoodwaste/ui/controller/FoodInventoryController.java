package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodCondition;
import com.smartfoodwaste.model.FoodConstants;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.service.ExpiryChecker;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.CsvExporter;
import com.smartfoodwaste.ui.util.FoodIconHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FoodInventoryController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilterCombo;
    @FXML private ComboBox<String> expiryFilterCombo;
    @FXML private ComboBox<String> storageFilterCombo;
    @FXML private Label scopeHintLabel;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private Label countLabel;

    @FXML private TableView<FoodItem> foodTable;
    @FXML private TableColumn<FoodItem, String> colId;
    @FXML private TableColumn<FoodItem, String> colName;
    @FXML private TableColumn<FoodItem, String> colCategory;
    @FXML private TableColumn<FoodItem, Number> colQuantity;
    @FXML private TableColumn<FoodItem, String> colUnit;
    @FXML private TableColumn<FoodItem, String> colExpiry;
    @FXML private TableColumn<FoodItem, String> colStorage;
    @FXML private TableColumn<FoodItem, String> colCondition;
    @FXML private TableColumn<FoodItem, String> colPrice;
    @FXML private TableColumn<FoodItem, String> colExpiryStatus;
    @FXML private TableColumn<FoodItem, String> colOwner;

    private final ObservableList<FoodItem> masterData = FXCollections.observableArrayList();
    private FilteredList<FoodItem> filteredData;

    @FXML
    public void initialize() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot access Food Inventory.");
            return;
        }

        boolean admin = UserSession.isAdmin();
        colOwner.setVisible(admin);
        scopeHintLabel.setText(admin
                ? "Administrator View: Global Food Inventory"
                : "Personal Inventory (" + UserSession.getCurrentUser().getUsername() + ")");

        List<String> categories = new ArrayList<>();
        categories.add("All Categories");
        categories.addAll(FoodConstants.CATEGORIES);
        categoryFilterCombo.setItems(FXCollections.observableArrayList(categories));
        categoryFilterCombo.setValue("All Categories");

        expiryFilterCombo.setItems(FXCollections.observableArrayList(
                "All Expiry", "Fresh", "Expiring Soon", "Urgent", "Expired"
        ));
        expiryFilterCombo.setValue("All Expiry");

        List<String> storages = new ArrayList<>();
        storages.add("All Storage");
        storages.addAll(FoodConstants.STORAGE_LOCATIONS);
        storageFilterCombo.setItems(FXCollections.observableArrayList(storages));
        storageFilterCombo.setValue("All Storage");

        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFoodId()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        colQuantity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getQuantity()));
        colUnit.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUnit()));
        colExpiry.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getExpiryDate()));
        colStorage.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStorageLocation()));
        colCondition.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFoodCondition().getDisplayName()));
        colPrice.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPurchasePrice() != null ? c.getValue().getPurchasePrice().toPlainString() : "0.00"
        ));
        colExpiryStatus.setCellValueFactory(c -> new SimpleStringProperty(ExpiryChecker.getExpiryLabel(c.getValue())));
        colOwner.setCellValueFactory(c -> {
            String owner = c.getValue().getOwnerUsername();
            return new SimpleStringProperty((owner == null || owner.isBlank()) ? "Unassigned (Legacy)" : owner);
        });

        colName.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                if (empty || name == null || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                FoodItem item = getTableRow().getItem();
                setGraphic(FoodIconHelper.createFoodNameCell(name, item.getCategory(), item.getIcon()));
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
                ExpiryStatus st = ExpiryChecker.getExpiryStatus(getTableRow().getItem());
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

        filteredData = new FilteredList<>(masterData, p -> true);
        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        categoryFilterCombo.valueProperty().addListener((obs, o, n) -> applyFilters());
        expiryFilterCombo.valueProperty().addListener((obs, o, n) -> applyFilters());
        storageFilterCombo.valueProperty().addListener((obs, o, n) -> applyFilters());

        SortedList<FoodItem> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(foodTable.comparatorProperty());
        foodTable.setItems(sortedData);

        loadFoodItems();
    }

    @FXML
    public void loadFoodItems() {
        FoodManager manager = null;
        try {
            manager = new FoodManager();
            List<FoodItem> list = manager.getAllFood();
            masterData.setAll(list);
            applyFilters();
            AnimationHelper.playEntrance(foodTable);
        } catch (Exception ex) {
            AlertHelper.showError("Database Error", "Unable to load food items: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String catFilter = categoryFilterCombo.getValue();
        String expFilter = expiryFilterCombo.getValue();
        String stoFilter = storageFilterCombo.getValue();

        filteredData.setPredicate(item -> {
            if (catFilter != null && !"All Categories".equals(catFilter)
                    && (item.getCategory() == null || !item.getCategory().equalsIgnoreCase(catFilter))) {
                return false;
            }
            if (stoFilter != null && !"All Storage".equals(stoFilter)
                    && (item.getStorageLocation() == null || !item.getStorageLocation().equalsIgnoreCase(stoFilter))) {
                return false;
            }
            if (expFilter != null && !"All Expiry".equals(expFilter)) {
                ExpiryStatus st = ExpiryChecker.getExpiryStatus(item);
                if (!st.getDisplayName().equalsIgnoreCase(expFilter)) {
                    return false;
                }
            }
            if (query.isEmpty()) {
                return true;
            }
            return (item.getFoodId() != null && item.getFoodId().toLowerCase().contains(query))
                    || (item.getName() != null && item.getName().toLowerCase().contains(query))
                    || (item.getCategory() != null && item.getCategory().toLowerCase().contains(query));
        });
        countLabel.setText(filteredData.size() + " item(s)");
    }

    @FXML
    private void handleClearSearch() {
        searchField.clear();
        categoryFilterCombo.setValue("All Categories");
        expiryFilterCombo.setValue("All Expiry");
        storageFilterCombo.setValue("All Storage");
    }

    @FXML
    private void handleUpdateSelected() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "You do not have permission to edit food items.");
            return;
        }
        FoodItem selected = foodTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a food item from the table to edit.");
            return;
        }

        Dialog<FoodItem> dialog = new Dialog<>();
        dialog.setTitle("Edit Food Item");
        dialog.setHeaderText("Editing Food ID: " + selected.getFoodId() + " (ID & Owner are locked)");
        if (SceneManager.getPrimaryStage() != null) {
            dialog.initOwner(SceneManager.getPrimaryStage());
        }

        ButtonType saveBtnType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField nameField = new TextField(selected.getName());
        ComboBox<String> categoryBox = new ComboBox<>(FXCollections.observableArrayList(FoodConstants.CATEGORIES));
        categoryBox.setValue(selected.getCategory());
        TextField quantityField = new TextField(String.valueOf(selected.getQuantity()));
        ComboBox<String> unitBox = new ComboBox<>(FXCollections.observableArrayList(FoodConstants.UNITS));
        unitBox.setValue(selected.getUnit());
        DatePicker purchasePicker = new DatePicker(selected.getPurchaseDate());
        DatePicker expiryPicker = new DatePicker(selected.getExpiryLocalDate() != null ? selected.getExpiryLocalDate() : LocalDate.now());
        ComboBox<String> storageBox = new ComboBox<>(FXCollections.observableArrayList(FoodConstants.STORAGE_LOCATIONS));
        storageBox.setValue(selected.getStorageLocation());
        ComboBox<FoodCondition> conditionBox = new ComboBox<>(FXCollections.observableArrayList(FoodCondition.values()));
        conditionBox.setValue(selected.getFoodCondition());
        TextField priceField = new TextField(selected.getPurchasePrice() != null ? selected.getPurchasePrice().toPlainString() : "0.00");
        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList(FoodConstants.STATUSES));
        statusBox.setValue(selected.getStatus());
        ComboBox<String> iconBox = new ComboBox<>(FoodIconHelper.ICON_OPTIONS);
        iconBox.setValue(FoodIconHelper.matchOptionForIcon(selected.getIcon()));
        TextArea notesArea = new TextArea(selected.getNotes());
        notesArea.setPrefRowCount(2);

        grid.add(new Label("Food Name:"), 0, 0);        grid.add(nameField, 1, 0);
        grid.add(new Label("Category:"), 0, 1);         grid.add(categoryBox, 1, 1);
        grid.add(new Label("Quantity:"), 0, 2);         grid.add(quantityField, 1, 2);
        grid.add(new Label("Unit:"), 0, 3);             grid.add(unitBox, 1, 3);
        grid.add(new Label("Purchase Date:"), 0, 4);    grid.add(purchasePicker, 1, 4);
        grid.add(new Label("Expiry Date:"), 0, 5);      grid.add(expiryPicker, 1, 5);
        grid.add(new Label("Storage Location:"), 0, 6); grid.add(storageBox, 1, 6);
        grid.add(new Label("Condition:"), 0, 7);        grid.add(conditionBox, 1, 7);
        grid.add(new Label("Purchase Price:"), 0, 8);   grid.add(priceField, 1, 8);
        grid.add(new Label("Status:"), 0, 9);           grid.add(statusBox, 1, 9);
        grid.add(new Label("Food Icon:"), 0, 10);       grid.add(iconBox, 1, 10);
        grid.add(new Label("Notes:"), 0, 11);           grid.add(notesArea, 1, 11);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn != saveBtnType) {
                return null;
            }
            try {
                int qty = Integer.parseInt(quantityField.getText().trim());
                BigDecimal price = priceField.getText().trim().isEmpty()
                        ? BigDecimal.ZERO
                        : new BigDecimal(priceField.getText().trim());

                FoodItem updated = new FoodItem(
                        selected.getMongoId(),
                        selected.getFoodId(),
                        nameField.getText().trim(),
                        categoryBox.getValue(),
                        qty,
                        unitBox.getValue(),
                        purchasePicker.getValue(),
                        expiryPicker.getValue() != null ? expiryPicker.getValue().toString() : "",
                        storageBox.getValue(),
                        conditionBox.getValue(),
                        price,
                        notesArea.getText().trim(),
                        selected.getOwnerUsername(),
                        selected.getCreatedAt(),
                        selected.getUpdatedAt(),
                        statusBox.getValue(),
                        FoodIconHelper.extractIconEmoji(iconBox.getValue())
                );
                FoodManager.validateFood(updated);
                return updated;
            } catch (Exception ex) {
                AlertHelper.showWarning("Validation Error", ex.getMessage());
                return null;
            }
        });

        Optional<FoodItem> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }

        FoodManager manager = null;
        try {
            manager = new FoodManager();
            manager.updateFoodItem(result.get());
            AlertHelper.showInfo("Updated", "Food item \"" + result.get().getName() + "\" updated successfully.");
            loadFoodItems();
        } catch (Exception ex) {
            AlertHelper.showError("Update Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleExportCsv() {
        List<String> headers = List.of(
                "Food ID", "Food Name", "Category", "Quantity", "Unit",
                "Purchase Date", "Expiry Date", "Storage", "Condition", "Price", "Expiry Status", "Status"
        );
        List<List<String>> rows = new ArrayList<>();
        for (FoodItem item : foodTable.getItems()) {
            rows.add(List.of(
                    item.getFoodId(),
                    item.getName(),
                    item.getCategory(),
                    String.valueOf(item.getQuantity()),
                    item.getUnit(),
                    item.getPurchaseDate() != null ? item.getPurchaseDate().toString() : "",
                    item.getExpiryDate(),
                    item.getStorageLocation(),
                    item.getFoodCondition().getDisplayName(),
                    item.getPurchasePrice() != null ? item.getPurchasePrice().toPlainString() : "0.00",
                    ExpiryChecker.getExpiryLabel(item),
                    item.getStatus()
            ));
        }
        CsvExporter.export(SceneManager.getPrimaryStage(), "food-inventory.csv", headers, rows);
    }

    @FXML
    private void handleDeleteSelected() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot delete food items.");
            return;
        }
        FoodItem selected = foodTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a food item from the table to delete.");
            return;
        }

        boolean confirmed = AlertHelper.showConfirmation(
                "Confirm Delete",
                "Are you sure you want to delete \"" + selected.getName() + "\" (ID: " + selected.getFoodId() + ")?"
        );
        if (!confirmed) {
            return;
        }

        FoodManager manager = null;
        try {
            manager = new FoodManager();
            manager.deleteFood(selected.getFoodId());
            AlertHelper.showInfo("Deleted", "Food item deleted successfully.");
            loadFoodItems();
        } catch (Exception ex) {
            AlertHelper.showError("Delete Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }
}
