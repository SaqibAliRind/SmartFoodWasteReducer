package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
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
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FoodInventoryController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private Label countLabel;

    @FXML private TableView<FoodItem> foodTable;
    @FXML private TableColumn<FoodItem, String> colId;
    @FXML private TableColumn<FoodItem, String> colName;
    @FXML private TableColumn<FoodItem, String> colCategory;
    @FXML private TableColumn<FoodItem, Number> colQuantity;
    @FXML private TableColumn<FoodItem, String> colExpiry;
    @FXML private TableColumn<FoodItem, String> colStatus;

    private final ObservableList<FoodItem> masterData = FXCollections.observableArrayList();
    private FilteredList<FoodItem> filteredData;

    @FXML
    public void initialize() {
        boolean admin = UserSession.isAdmin();
        updateButton.setVisible(admin);
        updateButton.setManaged(admin);
        updateButton.setDisable(!admin);
        deleteButton.setVisible(admin);
        deleteButton.setManaged(admin);
        deleteButton.setDisable(!admin);

        statusFilterCombo.setItems(FXCollections.observableArrayList("All", "Available", "Used", "Wasted"));
        statusFilterCombo.setValue("All");

        colId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        colQuantity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getQuantity()));
        colExpiry.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getExpiryDate()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));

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

        colStatus.setCellFactory(col -> new TableCell<>() {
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
                badge.getStyleClass().removeAll("pill-available", "pill-used", "pill-wasted");
                if ("Available".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("pill-available");
                } else if ("Used".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("pill-used");
                } else {
                    badge.getStyleClass().add("pill-wasted");
                }
                setGraphic(badge);
                setText(null);
            }
        });

        filteredData = new FilteredList<>(masterData, p -> true);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        statusFilterCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());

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
        String statusFilter = statusFilterCombo.getValue();

        filteredData.setPredicate(item -> {
            boolean matchesStatus = statusFilter == null
                    || "All".equals(statusFilter)
                    || (item.getStatus() != null && item.getStatus().equalsIgnoreCase(statusFilter));

            if (!matchesStatus) {
                return false;
            }
            if (query.isEmpty()) {
                return true;
            }
            return (item.getId() != null && item.getId().toLowerCase().contains(query))
                    || (item.getName() != null && item.getName().toLowerCase().contains(query))
                    || (item.getCategory() != null && item.getCategory().toLowerCase().contains(query));
        });
        countLabel.setText(filteredData.size() + " item(s)");
    }

    @FXML
    private void handleClearSearch() {
        searchField.clear();
        statusFilterCombo.setValue("All");
    }

    @FXML
    private void handleUpdateSelected() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin can edit food items.");
            return;
        }
        FoodItem selected = foodTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a food item from the table to edit.");
            return;
        }

        Dialog<FoodItem> dialog = new Dialog<>();
        dialog.setTitle("Edit Food Item");
        dialog.setHeaderText("Editing Food ID: " + selected.getId());
        if (SceneManager.getPrimaryStage() != null) {
            dialog.initOwner(SceneManager.getPrimaryStage());
        }

        ButtonType saveBtnType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(16));

        TextField nameField = new TextField(selected.getName());
        TextField categoryField = new TextField(selected.getCategory());
        TextField quantityField = new TextField(String.valueOf(selected.getQuantity()));
        DatePicker expiryPicker = new DatePicker(LocalDate.parse(selected.getExpiryDate()));
        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList("Available", "Used", "Wasted"));
        statusBox.setValue(selected.getStatus());
        ComboBox<String> iconBox = new ComboBox<>(FoodIconHelper.ICON_OPTIONS);
        iconBox.setValue(FoodIconHelper.matchOptionForIcon(selected.getIcon()));

        grid.add(new Label("Food Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Category:"), 0, 1);
        grid.add(categoryField, 1, 1);
        grid.add(new Label("Quantity:"), 0, 2);
        grid.add(quantityField, 1, 2);
        grid.add(new Label("Expiry Date:"), 0, 3);
        grid.add(expiryPicker, 1, 3);
        grid.add(new Label("Status:"), 0, 4);
        grid.add(statusBox, 1, 4);
        grid.add(new Label("Food Icon:"), 0, 5);
        grid.add(iconBox, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn != saveBtnType) {
                return null;
            }
            String name = nameField.getText().trim();
            String category = categoryField.getText().trim();
            String qtyText = quantityField.getText().trim();
            LocalDate exp = expiryPicker.getValue();
            String status = statusBox.getValue();

            if (name.isEmpty() || category.isEmpty() || qtyText.isEmpty() || exp == null || status == null) {
                AlertHelper.showWarning("Validation Error", "All fields are required.");
                return null;
            }
            if (name.matches(".*\\d.*") || category.matches(".*\\d.*")) {
                AlertHelper.showWarning("Validation Error", "Food name and category cannot contain numbers.");
                return null;
            }
            int qty;
            try {
                qty = Integer.parseInt(qtyText);
                if (qty <= 0) {
                    AlertHelper.showWarning("Validation Error", "Quantity must be greater than zero.");
                    return null;
                }
            } catch (NumberFormatException ex) {
                AlertHelper.showWarning("Validation Error", "Quantity must be a valid whole number.");
                return null;
            }
            return new FoodItem(selected.getId(), name, category, qty, exp.toString(), status,
                    FoodIconHelper.extractIconEmoji(iconBox.getValue()));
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
        List<String> headers = List.of("Food ID", "Food Name", "Category", "Quantity", "Expiry Date", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (FoodItem item : foodTable.getItems()) {
            rows.add(List.of(
                    item.getId(),
                    item.getName(),
                    item.getCategory(),
                    String.valueOf(item.getQuantity()),
                    item.getExpiryDate(),
                    item.getStatus()
            ));
        }
        CsvExporter.export(SceneManager.getPrimaryStage(), "food-inventory.csv", headers, rows);
    }

    @FXML
    private void handleDeleteSelected() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin can delete food items.");
            return;
        }
        FoodItem selected = foodTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a food item from the table to delete.");
            return;
        }

        boolean confirmed = AlertHelper.showConfirmation(
                "Confirm Delete",
                "Are you sure you want to delete \"" + selected.getName() + "\" (ID: " + selected.getId() + ")?"
        );
        if (!confirmed) {
            return;
        }

        FoodManager manager = null;
        try {
            manager = new FoodManager();
            manager.deleteFood(selected.getId());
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
