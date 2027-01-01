package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.NotificationHelper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.util.List;

public class DonationHistoryController implements DashboardChildController {

    @FXML private Label kpiTotalLabel;
    @FXML private Label kpiAvailableLabel;
    @FXML private Label kpiRequestedLabel;
    @FXML private Label kpiAcceptedLabel;
    @FXML private Label kpiCompletedLabel;
    @FXML private Label sectionTitleLabel;
    @FXML private Label sectionSubtitleLabel;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private TableView<Donation> donationsTable;
    @FXML private TableColumn<Donation, String> colId;
    @FXML private TableColumn<Donation, String> colFood;
    @FXML private TableColumn<Donation, Integer> colQty;
    @FXML private TableColumn<Donation, String> colUnit;
    @FXML private TableColumn<Donation, String> colDonor;
    @FXML private TableColumn<Donation, String> colRequester;
    @FXML private TableColumn<Donation, String> colPickup;
    @FXML private TableColumn<Donation, String> colStatus;
    @FXML private TableColumn<Donation, String> colDate;
    @FXML private TableColumn<Donation, Void> colActions;

    private final ObservableList<Donation> allItems = FXCollections.observableArrayList();
    private DashboardController parentDashboard;

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        if (UserSession.isRegularUser()) {
            sectionTitleLabel.setText("My Donation Requests");
            sectionSubtitleLabel.setText("Track your requested food pickups and cancel pending requests.");
        } else if (UserSession.isFoodDonor()) {
            sectionTitleLabel.setText("My Donations & Incoming Requests");
            sectionSubtitleLabel.setText("Accept or reject incoming requests, complete pickups, or cancel listings.");
        } else {
            sectionTitleLabel.setText("Global Donation Management");
            sectionSubtitleLabel.setText("Admin oversight of all food donations, requests, and completions.");
        }

        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Available", "Requested", "Accepted", "Completed", "Cancelled", "Rejected"
        ));
        statusFilterCombo.setValue("All");
        statusFilterCombo.valueProperty().addListener((o, ov, nv) -> applyFilters());
        searchField.textProperty().addListener((o, ov, nv) -> applyFilters());

        setupColumns();
        loadDonations();
        AnimationHelper.playEntrance(donationsTable);
    }

    private void setupColumns() {
        colId.setCellValueFactory(new PropertyValueFactory<>("donationId"));
        colFood.setCellValueFactory(new PropertyValueFactory<>("foodName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("donationQuantity"));
        colUnit.setCellValueFactory(new PropertyValueFactory<>("unit"));
        colDonor.setCellValueFactory(new PropertyValueFactory<>("donorName"));
        colRequester.setCellValueFactory(new PropertyValueFactory<>("requestedBy"));
        colPickup.setCellValueFactory(new PropertyValueFactory<>("pickupLocation"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("donationDate"));

        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(item);
                badge.getStyleClass().add("status-pill");
                DonationStatus st = DonationStatus.fromString(item);
                String bg = switch (st) {
                    case AVAILABLE -> "#DCFCE7; -fx-text-fill: #14532D;";
                    case REQUESTED -> "#FEF3C7; -fx-text-fill: #92400E;";
                    case ACCEPTED -> "#DBEAFE; -fx-text-fill: #1E40AF;";
                    case COMPLETED -> "#16A34A; -fx-text-fill: #FFFFFF;";
                    case CANCELLED, REJECTED -> "#FEE2E2; -fx-text-fill: #991B1B;";
                };
                badge.setStyle("-fx-background-color: " + bg + " -fx-padding: 3 10; -fx-background-radius: 12; -fx-font-weight: bold; -fx-font-size: 11px;");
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
                Donation d = getTableRow().getItem();
                DonationStatus st = d.getDonationStatus();
                HBox box = new HBox(6);
                box.setAlignment(Pos.CENTER_LEFT);

                boolean canManageDonor = UserSession.isAdmin()
                        || (UserSession.isFoodDonor() && UserSession.getCurrentUser().getUsername().equals(d.getDonorUsername()));
                boolean isRequester = UserSession.isRegularUser()
                        && UserSession.getCurrentUser().getUsername().equals(d.getRequestedBy());

                if (canManageDonor && st == DonationStatus.REQUESTED) {
                    Button acceptBtn = new Button("Accept");
                    acceptBtn.getStyleClass().add("btn-primary");
                    acceptBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 11px;");
                    acceptBtn.setOnAction(e -> runTransition(d.getDonationId(), "accept"));

                    Button rejectBtn = new Button("Reject");
                    rejectBtn.getStyleClass().add("btn-danger");
                    rejectBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 11px;");
                    rejectBtn.setOnAction(e -> runTransition(d.getDonationId(), "reject"));

                    box.getChildren().addAll(acceptBtn, rejectBtn);
                }

                if (canManageDonor && st == DonationStatus.ACCEPTED) {
                    Button completeBtn = new Button("Complete");
                    completeBtn.getStyleClass().add("btn-primary");
                    completeBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 11px;");
                    completeBtn.setOnAction(e -> runTransition(d.getDonationId(), "complete"));
                    box.getChildren().add(completeBtn);
                }

                if ((canManageDonor && st.isActiveReservation()) || (isRequester && st == DonationStatus.REQUESTED)) {
                    Button cancelBtn = new Button("Cancel");
                    cancelBtn.getStyleClass().add("btn-secondary");
                    cancelBtn.setStyle("-fx-padding: 4 10; -fx-font-size: 11px;");
                    cancelBtn.setOnAction(e -> runTransition(d.getDonationId(), "cancel"));
                    box.getChildren().add(cancelBtn);
                }

                setGraphic(box);
            }
        });
    }

    private void runTransition(String donationId, String action) {
        DonationManager dm = new DonationManager();
        try {
            Donation updated = switch (action) {
                case "accept" -> dm.acceptRequest(donationId);
                case "reject" -> dm.rejectRequest(donationId);
                case "complete" -> dm.completeDonation(donationId);
                case "cancel" -> dm.cancelDonation(donationId);
                default -> throw new IllegalArgumentException("Unknown action");
            };
            NotificationHelper.notifyDonationEvent(
                    action + "|" + updated.getDonationId(),
                    "Donation " + updated.getStatus(),
                    updated.getFoodName() + " (" + updated.getDonationId() + ") is now " + updated.getStatus() + "."
            );
            AlertHelper.showInfo("Status Updated",
                    "Donation " + updated.getDonationId() + " is now " + updated.getStatus() + ".");
            loadDonations();
            if (parentDashboard != null) parentDashboard.refreshNotifications();
        } catch (Exception ex) {
            AlertHelper.showError("Action Failed", ex.getMessage());
        } finally {
            dm.closeConnection();
        }
    }

    private void loadDonations() {
        DonationManager dm = new DonationManager();
        try {
            List<Donation> list;
            if (UserSession.isAdmin()) {
                list = dm.getAllDonations();
            } else if (UserSession.isFoodDonor()) {
                list = dm.getMyDonations();
            } else {
                list = dm.getMyRequests();
            }
            allItems.setAll(list);
            updateKpis(list);
            applyFilters();
        } catch (Exception ex) {
            AlertHelper.showError("Load Error", ex.getMessage());
        } finally {
            dm.closeConnection();
        }
    }

    private void updateKpis(List<Donation> list) {
        kpiTotalLabel.setText(String.valueOf(list.size()));
        kpiAvailableLabel.setText(String.valueOf(list.stream().filter(d -> d.getDonationStatus() == DonationStatus.AVAILABLE).count()));
        kpiRequestedLabel.setText(String.valueOf(list.stream().filter(d -> d.getDonationStatus() == DonationStatus.REQUESTED).count()));
        kpiAcceptedLabel.setText(String.valueOf(list.stream().filter(d -> d.getDonationStatus() == DonationStatus.ACCEPTED).count()));
        kpiCompletedLabel.setText(String.valueOf(list.stream().filter(d -> d.getDonationStatus() == DonationStatus.COMPLETED).count()));
    }

    private void applyFilters() {
        String search = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String statusFilter = statusFilterCombo.getValue();

        List<Donation> filtered = allItems.stream().filter(d -> {
            boolean statusMatch = statusFilter == null || "All".equals(statusFilter)
                    || d.getStatus().equalsIgnoreCase(statusFilter);
            boolean searchMatch = search.isEmpty()
                    || (d.getDonationId() != null && d.getDonationId().toLowerCase().contains(search))
                    || (d.getFoodName() != null && d.getFoodName().toLowerCase().contains(search))
                    || (d.getDonorName() != null && d.getDonorName().toLowerCase().contains(search))
                    || (d.getRequestedBy() != null && d.getRequestedBy().toLowerCase().contains(search));
            return statusMatch && searchMatch;
        }).toList();

        donationsTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleRefresh() {
        loadDonations();
    }
}
