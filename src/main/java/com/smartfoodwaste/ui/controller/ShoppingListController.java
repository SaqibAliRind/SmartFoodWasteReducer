package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.ShoppingListManager;
import com.smartfoodwaste.model.FoodConstants;
import com.smartfoodwaste.model.ShoppingList;
import com.smartfoodwaste.model.ShoppingListItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.NotificationHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

public class ShoppingListController implements DashboardChildController {

    @FXML private Label totalItemsLabel;
    @FXML private Label pendingItemsLabel;
    @FXML private Label purchasedItemsLabel;

    @FXML private VBox addBarCard;
    @FXML private TextField ingredientNameField;
    @FXML private TextField quantityField;
    @FXML private ComboBox<String> unitCombo;
    @FXML private ComboBox<String> statusFilterCombo;

    @FXML private TableView<ShoppingListItem> shoppingTable;
    @FXML private TableColumn<ShoppingListItem, String> colName;
    @FXML private TableColumn<ShoppingListItem, Double> colQty;
    @FXML private TableColumn<ShoppingListItem, String> colUnit;
    @FXML private TableColumn<ShoppingListItem, String> colSource;
    @FXML private TableColumn<ShoppingListItem, String> colStatus;
    @FXML private TableColumn<ShoppingListItem, Void> colActions;

    private final ObservableList<ShoppingListItem> allItems = FXCollections.observableArrayList();
    private DashboardController parentDashboard;

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        if (UserSession.isFoodDonor()) {
            AlertHelper.showError("Access Denied", "Food Donors cannot access personal shopping lists.");
            addBarCard.setDisable(true);
            shoppingTable.setDisable(true);
            return;
        }

        unitCombo.setItems(FXCollections.observableArrayList(FoodConstants.UNITS));
        unitCombo.setValue("Pieces");

        statusFilterCombo.setItems(FXCollections.observableArrayList("All", "Pending", "Purchased"));
        statusFilterCombo.setValue("All");
        statusFilterCombo.valueProperty().addListener((o, ov, nv) -> applyFilter());

        setupTable();
        loadShoppingList();
        AnimationHelper.playEntrance(shoppingTable);
    }

    private void setupTable() {
        colName.setCellValueFactory(new PropertyValueFactory<>("ingredientName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colUnit.setCellValueFactory(new PropertyValueFactory<>("unit"));
        colSource.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getSourceRecipeId() != null ? cell.getValue().getSourceRecipeId() : "Manual"
        ));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().isPurchased() ? "Purchased" : "Pending"
        ));

        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(status);
                String style = "Purchased".equals(status)
                        ? "-fx-background-color: #16A34A; -fx-text-fill: #FFFFFF;"
                        : "-fx-background-color: #FEF3C7; -fx-text-fill: #92400E;";
                badge.setStyle(style + " -fx-padding: 3 10; -fx-background-radius: 12; -fx-font-size: 11px; -fx-font-weight: bold;");
                setGraphic(badge);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                ShoppingListItem item = getTableRow().getItem();
                HBox box = new HBox(6);
                box.setAlignment(Pos.CENTER_LEFT);

                Button toggleBtn = new Button(item.isPurchased() ? "Unmark" : "Purchased");
                toggleBtn.getStyleClass().add(item.isPurchased() ? "btn-secondary" : "btn-primary");
                toggleBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 11px;");
                toggleBtn.setOnAction(e -> handleTogglePurchased(item));

                Button editBtn = new Button("Edit");
                editBtn.getStyleClass().add("btn-secondary");
                editBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 11px;");
                editBtn.setOnAction(e -> handleEditItem(item));

                Button removeBtn = new Button("Remove");
                removeBtn.getStyleClass().add("btn-danger");
                removeBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 11px;");
                removeBtn.setOnAction(e -> handleRemoveItem(item));

                box.getChildren().addAll(toggleBtn, editBtn, removeBtn);
                setGraphic(box);
            }
        });
    }

    private void loadShoppingList() {
        ShoppingListManager slm = new ShoppingListManager();
        try {
            ShoppingList list = slm.getOrCreateMyShoppingList();
            allItems.setAll(list.getItems());

            long purchased = list.getItems().stream().filter(ShoppingListItem::isPurchased).count();
            long pending = list.getItems().size() - purchased;

            totalItemsLabel.setText(String.valueOf(list.getItems().size()));
            pendingItemsLabel.setText(String.valueOf(pending));
            purchasedItemsLabel.setText(String.valueOf(purchased));
            applyFilter();
        } catch (Exception ex) {
            AlertHelper.showError("Shopping List Error", ex.getMessage());
        } finally {
            slm.closeConnection();
        }
    }

    private void applyFilter() {
        String filter = statusFilterCombo.getValue();
        List<ShoppingListItem> filtered = allItems.stream().filter(i -> {
            if ("Pending".equals(filter)) return !i.isPurchased();
            if ("Purchased".equals(filter)) return i.isPurchased();
            return true;
        }).toList();
        shoppingTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleAddManualItem() {
        String name = ingredientNameField.getText();
        double qty;
        try {
            qty = Double.parseDouble(quantityField.getText().trim());
        } catch (Exception ex) {
            AlertHelper.showWarning("Validation", "Please enter a valid positive quantity.");
            return;
        }
        ShoppingListManager slm = new ShoppingListManager();
        try {
            slm.addManualItem(name, qty, unitCombo.getValue());
            ingredientNameField.clear();
            quantityField.clear();
            loadShoppingList();
        } catch (Exception ex) {
            AlertHelper.showError("Add Item Failed", ex.getMessage());
        } finally {
            slm.closeConnection();
        }
    }

    private void handleTogglePurchased(ShoppingListItem item) {
        ShoppingListManager slm = new ShoppingListManager();
        try {
            boolean next = !item.isPurchased();
            slm.markItemPurchased(item.getItemId(), next);
            if (next) {
                NotificationHelper.notifyRecipeOrShoppingEvent(
                        "PURCHASED|" + item.getItemId(),
                        "Shopping Item Purchased",
                        item.getIngredientName() + " marked as purchased."
                );
            }
            loadShoppingList();
        } catch (Exception ex) {
            AlertHelper.showError("Update Failed", ex.getMessage());
        } finally {
            slm.closeConnection();
        }
    }

    private void handleEditItem(ShoppingListItem item) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Shopping Item");
        dialog.setHeaderText("Update quantity or unit for " + item.getIngredientName());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));

        TextField qtyField = new TextField(String.valueOf(item.getQuantity()));
        ComboBox<String> unitBox = new ComboBox<>(FXCollections.observableArrayList(FoodConstants.UNITS));
        unitBox.setValue(item.getUnit());

        grid.add(new Label("Quantity *"), 0, 0);
        grid.add(qtyField, 1, 0);
        grid.add(new Label("Unit *"), 0, 1);
        grid.add(unitBox, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            ShoppingListManager slm = new ShoppingListManager();
            try {
                double newQty = Double.parseDouble(qtyField.getText().trim());
                slm.updateItemQuantityAndUnit(item.getItemId(), newQty, unitBox.getValue());
                loadShoppingList();
            } catch (Exception ex) {
                AlertHelper.showError("Edit Failed", ex.getMessage());
            } finally {
                slm.closeConnection();
            }
        }
    }

    private void handleRemoveItem(ShoppingListItem item) {
        ShoppingListManager slm = new ShoppingListManager();
        try {
            slm.removeItem(item.getItemId());
            loadShoppingList();
        } catch (Exception ex) {
            AlertHelper.showError("Remove Failed", ex.getMessage());
        } finally {
            slm.closeConnection();
        }
    }

    @FXML
    private void handleClearPurchased() {
        ShoppingListManager slm = new ShoppingListManager();
        try {
            slm.clearPurchasedItems();
            loadShoppingList();
        } catch (Exception ex) {
            AlertHelper.showError("Clear Failed", ex.getMessage());
        } finally {
            slm.closeConnection();
        }
    }

    @FXML
    private void handleRefresh() {
        loadShoppingList();
    }
}
