package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class DonorDashboardController implements DashboardChildController {

    @FXML private Label heroDateLabel;
    @FXML private Label welcomeTitleLabel;
    @FXML private StackPane heroEmblemBox;

    @FXML private VBox cardListings;
    @FXML private VBox cardAvailable;
    @FXML private VBox cardPending;
    @FXML private VBox cardAccepted;
    @FXML private VBox cardCompleted;

    @FXML private Label listingsCountLabel;
    @FXML private Label availableCountLabel;
    @FXML private Label pendingCountLabel;
    @FXML private Label acceptedCountLabel;
    @FXML private Label completedCountLabel;
    @FXML private Label totalDonatedQtyLabel;

    private DashboardController parentDashboard;

    @Override
    public void setParentDashboard(DashboardController parentDashboard) {
        this.parentDashboard = parentDashboard;
    }

    @FXML
    public void initialize() {
        User user = UserSession.getCurrentUser();
        welcomeTitleLabel.setText("Welcome, " + (user != null ? user.getFullName() : "Food Donor") + "!");
        heroDateLabel.setText("Donor Portal  •  " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy")));
        AnimationHelper.playGentleFloat(heroEmblemBox);

        List<VBox> cards = List.of(cardListings, cardAvailable, cardPending, cardAccepted, cardCompleted);
        cards.forEach(AnimationHelper::attachCardHover);
        AnimationHelper.playStaggeredEntrance(cards);

        refreshData();
    }

    @FXML
    public void refreshData() {
        if (!UserSession.isLoggedIn() || (!UserSession.isFoodDonor() && !UserSession.isAdmin())) {
            return;
        }
        DonationManager dm = new DonationManager();
        try {
            List<Donation> myDonations = dm.getMyDonations();
            long available = myDonations.stream().filter(d -> d.getDonationStatus() == DonationStatus.AVAILABLE).count();
            long pending = myDonations.stream().filter(d -> d.getDonationStatus() == DonationStatus.REQUESTED).count();
            long accepted = myDonations.stream().filter(d -> d.getDonationStatus() == DonationStatus.ACCEPTED).count();
            long completed = myDonations.stream().filter(d -> d.getDonationStatus() == DonationStatus.COMPLETED).count();
            int completedQty = myDonations.stream()
                    .filter(d -> d.getDonationStatus() == DonationStatus.COMPLETED)
                    .mapToInt(Donation::getDonationQuantity)
                    .sum();

            AnimationHelper.playCountUp(listingsCountLabel, myDonations.size(), "");
            AnimationHelper.playCountUp(availableCountLabel, (int) available, "");
            AnimationHelper.playCountUp(pendingCountLabel, (int) pending, "");
            AnimationHelper.playCountUp(acceptedCountLabel, (int) accepted, "");
            AnimationHelper.playCountUp(completedCountLabel, (int) completed, "");
            if (totalDonatedQtyLabel != null) {
                long totalCount = myDonations.size();
                double rate = totalCount > 0 ? Math.round((completed * 1000.0) / totalCount) / 10.0 : 0.0;
                totalDonatedQtyLabel.setText("Completed Donated Quantity: " + completedQty + " units  •  Completion Rate: " + rate + "%");
            }
        } catch (Exception ex) {
            AlertHelper.showError("Donor Dashboard Error", ex.getMessage());
        } finally {
            dm.closeConnection();
        }
    }

    @FXML private void handleAddDonation() { if (parentDashboard != null) parentDashboard.openDonation(); }
    @FXML private void handleDonationHistory() { if (parentDashboard != null) parentDashboard.openDonationHistory(); }
    @FXML private void handleSettings() { if (parentDashboard != null) parentDashboard.openSettings(); }
}
