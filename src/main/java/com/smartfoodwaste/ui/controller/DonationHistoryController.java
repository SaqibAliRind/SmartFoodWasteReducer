package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.CsvExporter;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DonationHistoryController {

    @FXML private TextField searchField;
    @FXML private Label countLabel;
    @FXML private Button updateStatusButton;
    @FXML private TableView<Donation> donationTable;
    @FXML private TableColumn<Donation, String> colDonationId;
    @FXML private TableColumn<Donation, String> colFoodName;
    @FXML private TableColumn<Donation, String> colDonorName;
    @FXML private TableColumn<Donation, String> colDonorContact;
    @FXML private TableColumn<Donation, Number> colQuantity;
    @FXML private TableColumn<Donation, String> colDate;
    @FXML private TableColumn<Donation, String> colStatus;

    private final ObservableList<Donation> masterData = FXCollections.observableArrayList();
    private FilteredList<Donation> filteredData;

    @FXML
    public void initialize() {
        if (updateStatusButton != null) {
            boolean admin = UserSession.isAdmin();
            updateStatusButton.setVisible(admin);
            updateStatusButton.setManaged(admin);
            updateStatusButton.setDisable(!admin);
        }
        colDonationId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDonationId()));
        colFoodName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFoodName()));
        colDonorName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDonorName()));
        colDonorContact.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDonorContact()));
        colQuantity.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getQuantity()));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDonationDate()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));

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
                badge.getStyleClass().removeAll("pill-pending", "pill-donated", "pill-completed");
                if ("Completed".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("pill-completed");
                } else if ("Donated".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("pill-donated");
                } else {
                    badge.getStyleClass().add("pill-pending");
                }
                setGraphic(badge);
                setText(null);
            }
        });

        filteredData = new FilteredList<>(masterData, d -> true);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter());

        SortedList<Donation> sorted = new SortedList<>(filteredData);
        sorted.comparatorProperty().bind(donationTable.comparatorProperty());
        donationTable.setItems(sorted);

        loadDonations();
    }

    @FXML
    public void loadDonations() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin users can view donation history.");
            return;
        }
        DonationManager manager = null;
        try {
            manager = new DonationManager();
            List<Donation> list = manager.getAllDonations();
            masterData.setAll(list);
            applyFilter();
        } catch (Exception ex) {
            AlertHelper.showError("Donation History Error", "Unable to load donations: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private void applyFilter() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        filteredData.setPredicate(d -> {
            if (query.isEmpty()) {
                return true;
            }
            return (d.getDonationId() != null && d.getDonationId().toLowerCase().contains(query))
                    || (d.getFoodName() != null && d.getFoodName().toLowerCase().contains(query))
                    || (d.getDonorName() != null && d.getDonorName().toLowerCase().contains(query));
        });
        countLabel.setText(filteredData.size() + " donation(s)");
    }

    @FXML
    private void handleUpdateStatus() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Admin users can update donation status.");
            return;
        }
        Donation selected = donationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a donation record to update.");
            return;
        }

        ChoiceDialog<String> dialog = new ChoiceDialog<>(selected.getStatus(), "Pending", "Donated", "Completed");
        dialog.setTitle("Update Donation Status");
        dialog.setHeaderText("Donation ID: " + selected.getDonationId() + " (" + selected.getFoodName() + ")");
        dialog.setContentText("New Status:");
        if (SceneManager.getPrimaryStage() != null) {
            dialog.initOwner(SceneManager.getPrimaryStage());
        }

        Optional<String> choice = dialog.showAndWait();
        if (choice.isEmpty() || choice.get().equals(selected.getStatus())) {
            return;
        }

        DonationManager manager = null;
        try {
            manager = new DonationManager();
            manager.updateDonationStatus(selected.getDonationId(), choice.get());
            AlertHelper.showInfo("Updated", "Donation status updated to " + choice.get() + ".");
            loadDonations();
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
                "Donation ID", "Food Name", "Donor Name", "Donor Contact", "Quantity", "Donation Date", "Status"
        );
        List<List<String>> rows = new ArrayList<>();
        for (Donation d : donationTable.getItems()) {
            rows.add(List.of(
                    d.getDonationId(),
                    d.getFoodName(),
                    d.getDonorName(),
                    d.getDonorContact(),
                    String.valueOf(d.getQuantity()),
                    d.getDonationDate(),
                    d.getStatus()
            ));
        }
        CsvExporter.export(SceneManager.getPrimaryStage(), "donation-history.csv", headers, rows);
    }
}
