package com.smartfoodwaste.manager;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.User;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages food donation listings, requests, status transitions, and atomic inventory reservations.
 */
public class DonationManager {

    private final MongoDBConnection connection;
    private final MongoCollection<Document> donationCollection;
    private final MongoCollection<Document> counterCollection;
    private final FoodManager foodManager;

    public DonationManager() {
        this.connection = new MongoDBConnection();
        MongoDatabase database = connection.getDatabase();
        this.donationCollection = database.getCollection("Donations");
        this.counterCollection = database.getCollection("counters");
        this.foodManager = new FoodManager();
    }

    public String generateNextDonationId() {
        Document updated = counterCollection.findOneAndUpdate(
                Filters.eq("_id", "donation_id"),
                Updates.inc("seq", 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
        long seq = updated != null && updated.get("seq") != null ? ((Number) updated.get("seq")).longValue() : 1L;
        String candidate = String.format("DON-%04d", seq);
        while (donationCollection.countDocuments(Filters.eq("donationId", candidate)) > 0) {
            updated = counterCollection.findOneAndUpdate(
                    Filters.eq("_id", "donation_id"),
                    Updates.inc("seq", 1L),
                    new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
            );
            seq = updated != null && updated.get("seq") != null ? ((Number) updated.get("seq")).longValue() : seq + 1;
            candidate = String.format("DON-%04d", seq);
        }
        return candidate;
    }

    /**
     * Creates an inventory-backed donation listing (FOOD_DONOR or ADMIN only).
     */
    public Donation createDonation(String foodItemId, int donationQuantity, String pickupLocation, String notes) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isRegularUser()) {
            throw new SecurityException("Access Denied! Regular Users cannot create donation listings.");
        }
        if (foodItemId == null || foodItemId.isBlank()) {
            throw new IllegalArgumentException("Please select a food item.");
        }
        if (donationQuantity <= 0) {
            throw new IllegalArgumentException("Donation quantity must be greater than zero.");
        }
        if (pickupLocation == null || pickupLocation.isBlank()) {
            throw new IllegalArgumentException("Pickup location is required.");
        }

        User currentUser = UserSession.getCurrentUser();
        FoodItem item = foodManager.findByIdInternal(foodItemId.trim());
        if (item == null) {
            throw new IllegalArgumentException("Food item not found: " + foodItemId);
        }

        String ownerUsername = item.getOwnerUsername();
        if (!UserSession.isAdmin() && !currentUser.getUsername().equals(ownerUsername)) {
            throw new SecurityException("Access Denied! You can only donate food items from your own inventory.");
        }
        if (ownerUsername == null || ownerUsername.isBlank()) {
            ownerUsername = currentUser.getUsername();
        }

        // Atomically reserve inventory before creating donation record
        FoodItem reservedItem = foodManager.reserveForDonation(item.getId(), ownerUsername, donationQuantity);

        String donationId = generateNextDonationId();
        LocalDateTime now = LocalDateTime.now();
        String donorName = currentUser.getFullName() != null && !currentUser.getFullName().isBlank()
                ? currentUser.getFullName() : currentUser.getUsername();
        String donorContact = currentUser.getPhone() != null && !currentUser.getPhone().isBlank()
                ? currentUser.getPhone() : currentUser.getEmail();

        Donation donation = new Donation();
        donation.setDonationId(donationId);
        donation.setFoodItemId(item.getId());
        donation.setFoodName(item.getName());
        donation.setDonorUsername(ownerUsername);
        donation.setDonorName(donorName);
        donation.setDonorContact(donorContact);
        donation.setDonationQuantity(donationQuantity);
        donation.setAvailableQuantity(reservedItem.getUnreservedQuantity());
        donation.setUnit(item.getUnit());
        donation.setPickupLocation(pickupLocation.trim());
        donation.setNotes(notes);
        donation.setDonationStatus(DonationStatus.AVAILABLE);
        donation.setDonationDate(LocalDate.now().toString());
        donation.setCreatedAt(now);
        donation.setUpdatedAt(now);

        try {
            donationCollection.insertOne(toDocument(donation));
            return donation;
        } catch (Exception ex) {
            foodManager.releaseReservation(item.getId(), ownerUsername, donationQuantity);
            throw new RuntimeException("Failed to save donation listing: " + ex.getMessage(), ex);
        }
    }

    /**
     * Legacy helper preserved for compatibility; enforces donor/admin role.
     */
    public void addDonation(Donation donation) {
        if (!UserSession.isLoggedIn() || UserSession.isRegularUser()) {
            throw new SecurityException("Access Denied! Only Food Donors or Admins can add donations.");
        }
        if (donation == null || donation.getFoodName() == null || donation.getFoodName().isBlank()) {
            throw new IllegalArgumentException("Food name is required.");
        }
        if (donation.getDonationQuantity() <= 0) {
            throw new IllegalArgumentException("Donation quantity must be greater than zero.");
        }
        if (donation.getDonationId() == null || donation.getDonationId().isBlank()) {
            donation.setDonationId(generateNextDonationId());
        }
        if (donation.getDonorUsername() == null || donation.getDonorUsername().isBlank()) {
            donation.setDonorUsername(UserSession.getCurrentUser().getUsername());
        }
        donationCollection.insertOne(toDocument(donation));
    }

    /**
     * Regular User (or Admin) requests an AVAILABLE donation.
     */
    public Donation requestDonation(String donationId, int requestedQuantity, String notes) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isFoodDonor()) {
            throw new SecurityException("Access Denied! Food Donors cannot request donations.");
        }
        Donation existing = findByDonationIdInternal(donationId);
        if (existing == null) {
            throw new IllegalArgumentException("Donation not found: " + donationId);
        }
        User current = UserSession.getCurrentUser();
        if (current.getUsername().equals(existing.getDonorUsername())) {
            throw new SecurityException("You cannot request your own donation.");
        }
        if (!existing.getDonationStatus().canTransitionTo(DonationStatus.REQUESTED)) {
            throw new IllegalStateException("Donation is not available for request (status: " + existing.getStatus() + ").");
        }
        if (requestedQuantity <= 0 || requestedQuantity > existing.getDonationQuantity()) {
            throw new IllegalArgumentException("Requested quantity must be between 1 and " + existing.getDonationQuantity() + ".");
        }

        LocalDateTime now = LocalDateTime.now();
        String recipientName = current.getFullName() != null && !current.getFullName().isBlank()
                ? current.getFullName() : current.getUsername();

        Document updated = donationCollection.findOneAndUpdate(
                Filters.and(
                        Filters.eq("donationId", donationId),
                        Filters.eq("status", DonationStatus.AVAILABLE.name())
                ),
                Updates.combine(
                        Updates.set("status", DonationStatus.REQUESTED.name()),
                        Updates.set("requestedBy", current.getUsername()),
                        Updates.set("recipientName", recipientName),
                        Updates.set("notes", notes != null && !notes.isBlank() ? notes.trim() : existing.getNotes()),
                        Updates.set("updatedAt", now.toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            throw new IllegalStateException("Donation is no longer available.");
        }
        return mapDocument(updated);
    }

    /**
     * Food Donor (owner) or Admin accepts a REQUESTED donation.
     */
    public Donation acceptRequest(String donationId) {
        Donation existing = requireDonorOrAdminOwnership(donationId);
        if (!existing.getDonationStatus().canTransitionTo(DonationStatus.ACCEPTED)) {
            throw new IllegalStateException("Only REQUESTED donations can be accepted.");
        }
        Document updated = donationCollection.findOneAndUpdate(
                Filters.and(
                        Filters.eq("donationId", donationId),
                        Filters.eq("status", DonationStatus.REQUESTED.name())
                ),
                Updates.combine(
                        Updates.set("status", DonationStatus.ACCEPTED.name()),
                        Updates.set("updatedAt", LocalDateTime.now().toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            throw new IllegalStateException("Donation state changed concurrently.");
        }
        return mapDocument(updated);
    }

    /**
     * Food Donor (owner) or Admin rejects a REQUESTED donation and releases reserved inventory.
     */
    public Donation rejectRequest(String donationId) {
        Donation existing = requireDonorOrAdminOwnership(donationId);
        if (!existing.getDonationStatus().canTransitionTo(DonationStatus.REJECTED)) {
            throw new IllegalStateException("Only REQUESTED donations can be rejected.");
        }
        Document updated = donationCollection.findOneAndUpdate(
                Filters.and(
                        Filters.eq("donationId", donationId),
                        Filters.eq("status", DonationStatus.REQUESTED.name())
                ),
                Updates.combine(
                        Updates.set("status", DonationStatus.REJECTED.name()),
                        Updates.set("updatedAt", LocalDateTime.now().toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            throw new IllegalStateException("Donation state changed concurrently.");
        }
        if (existing.getFoodItemId() != null && !existing.getFoodItemId().isBlank()) {
            foodManager.releaseReservation(existing.getFoodItemId(), existing.getDonorUsername(), existing.getDonationQuantity());
        }
        return mapDocument(updated);
    }

    /**
     * Completes an ACCEPTED donation after atomically deducting inventory.
     */
    public Donation completeDonation(String donationId) {
        Donation existing = requireDonorOrAdminOwnership(donationId);
        if (!existing.getDonationStatus().canTransitionTo(DonationStatus.COMPLETED)) {
            throw new IllegalStateException("Donation cannot be completed from status: " + existing.getStatus());
        }

        if (existing.getFoodItemId() != null && !existing.getFoodItemId().isBlank()) {
            boolean deducted = foodManager.deductCompletedDonation(
                    existing.getFoodItemId(),
                    existing.getDonorUsername(),
                    existing.getDonationQuantity()
            );
            if (!deducted) {
                throw new IllegalStateException("Inventory deduction failed; cannot mark donation as COMPLETED.");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        Document updated = donationCollection.findOneAndUpdate(
                Filters.and(
                        Filters.eq("donationId", donationId),
                        Filters.eq("status", DonationStatus.ACCEPTED.name())
                ),
                Updates.combine(
                        Updates.set("status", DonationStatus.COMPLETED.name()),
                        Updates.set("completedAt", now.toString()),
                        Updates.set("updatedAt", now.toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            throw new IllegalStateException("Donation was already completed or modified concurrently.");
        }
        return mapDocument(updated);
    }

    /**
     * Cancels an AVAILABLE, REQUESTED, or ACCEPTED donation and releases reserved inventory.
     */
    public Donation cancelDonation(String donationId) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        Donation existing = findByDonationIdInternal(donationId);
        if (existing == null) {
            throw new IllegalArgumentException("Donation not found: " + donationId);
        }
        User current = UserSession.getCurrentUser();
        boolean isOwnerDonor = UserSession.isFoodDonor() && current.getUsername().equals(existing.getDonorUsername());
        boolean isRequester = UserSession.isRegularUser()
                && current.getUsername().equals(existing.getRequestedBy())
                && existing.getDonationStatus() == DonationStatus.REQUESTED;
        if (!UserSession.isAdmin() && !isOwnerDonor && !isRequester) {
            throw new SecurityException("Access Denied! You do not have permission to cancel this donation.");
        }
        if (!existing.getDonationStatus().canTransitionTo(DonationStatus.CANCELLED)) {
            throw new IllegalStateException("Donation cannot be cancelled from status: " + existing.getStatus());
        }

        Document updated = donationCollection.findOneAndUpdate(
                Filters.and(
                        Filters.eq("donationId", donationId),
                        Filters.in("status", List.of(
                                DonationStatus.AVAILABLE.name(),
                                DonationStatus.REQUESTED.name(),
                                DonationStatus.ACCEPTED.name()
                        ))
                ),
                Updates.combine(
                        Updates.set("status", DonationStatus.CANCELLED.name()),
                        Updates.set("updatedAt", LocalDateTime.now().toString())
                ),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null) {
            throw new IllegalStateException("Donation could not be cancelled concurrently.");
        }
        if (existing.getFoodItemId() != null && !existing.getFoodItemId().isBlank()) {
            foodManager.releaseReservation(existing.getFoodItemId(), existing.getDonorUsername(), existing.getDonationQuantity());
        }
        return mapDocument(updated);
    }

    public List<Donation> getAvailableDonations() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        return queryList(Filters.in("status", List.of(DonationStatus.AVAILABLE.name(), "Available", "Pending")));
    }

    public List<Donation> getMyDonations() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isAdmin()) {
            return getAllDonations();
        }
        if (!UserSession.isFoodDonor()) {
            throw new SecurityException("Access Denied! Only Food Donors can view their donation listings.");
        }
        return queryList(Filters.eq("donorUsername", UserSession.getCurrentUser().getUsername()));
    }

    public List<Donation> getMyRequests() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isAdmin()) {
            return queryList(Filters.ne("requestedBy", null));
        }
        if (!UserSession.isRegularUser()) {
            throw new SecurityException("Access Denied! Only Regular Users can view their donation requests.");
        }
        return queryList(Filters.eq("requestedBy", UserSession.getCurrentUser().getUsername()));
    }

    public List<Donation> getAllDonations() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admins can view all donations.");
        }
        return queryList(new Document());
    }

    public Donation getDonationById(String donationId) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        Donation d = findByDonationIdInternal(donationId);
        if (d == null) {
            return null;
        }
        String username = UserSession.getCurrentUser().getUsername();
        if (UserSession.isAdmin()
                || username.equals(d.getDonorUsername())
                || username.equals(d.getRequestedBy())
                || d.getDonationStatus() == DonationStatus.AVAILABLE) {
            return d;
        }
        throw new SecurityException("Access Denied! You cannot view this donation record.");
    }

    private Donation requireDonorOrAdminOwnership(String donationId) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (UserSession.isRegularUser()) {
            throw new SecurityException("Access Denied! Regular Users cannot manage donor listings.");
        }
        Donation existing = findByDonationIdInternal(donationId);
        if (existing == null) {
            throw new IllegalArgumentException("Donation not found: " + donationId);
        }
        if (!UserSession.isAdmin() && !UserSession.getCurrentUser().getUsername().equals(existing.getDonorUsername())) {
            throw new SecurityException("Access Denied! You can only manage your own donations.");
        }
        return existing;
    }

    private Donation findByDonationIdInternal(String donationId) {
        if (donationId == null || donationId.isBlank()) {
            return null;
        }
        Document doc = donationCollection.find(Filters.eq("donationId", donationId.trim())).first();
        return doc != null ? mapDocument(doc) : null;
    }

    private List<Donation> queryList(Bson filter) {
        List<Donation> list = new ArrayList<>();
        for (Document doc : donationCollection.find(filter).sort(Sorts.descending("createdAt"))) {
            list.add(mapDocument(doc));
        }
        return list;
    }

    private Document toDocument(Donation d) {
        Document doc = new Document()
                .append("donationId", d.getDonationId())
                .append("foodItemId", d.getFoodItemId())
                .append("foodName", d.getFoodName())
                .append("donorUsername", d.getDonorUsername())
                .append("donorName", d.getDonorName())
                .append("donorContact", d.getDonorContact())
                .append("requestedBy", d.getRequestedBy())
                .append("recipientName", d.getRecipientName())
                .append("donationQuantity", d.getDonationQuantity())
                .append("quantity", d.getDonationQuantity())
                .append("availableQuantity", d.getAvailableQuantity())
                .append("unit", d.getUnit())
                .append("pickupLocation", d.getPickupLocation())
                .append("notes", d.getNotes())
                .append("status", d.getDonationStatus().name())
                .append("donationDate", d.getDonationDate())
                .append("createdAt", d.getCreatedAt() != null ? d.getCreatedAt().toString() : LocalDateTime.now().toString())
                .append("updatedAt", d.getUpdatedAt() != null ? d.getUpdatedAt().toString() : LocalDateTime.now().toString());
        if (d.getCompletedAt() != null) {
            doc.append("completedAt", d.getCompletedAt().toString());
        }
        return doc;
    }

    private Donation mapDocument(Document doc) {
        Donation d = new Donation();
        d.setDonationId(doc.getString("donationId"));
        d.setFoodItemId(doc.getString("foodItemId"));
        d.setFoodName(doc.getString("foodName"));
        d.setDonorUsername(doc.getString("donorUsername"));
        d.setDonorName(doc.getString("donorName"));
        d.setDonorContact(doc.getString("donorContact"));
        d.setRequestedBy(doc.getString("requestedBy"));
        d.setRecipientName(doc.getString("recipientName"));
        int qty = doc.get("donationQuantity") instanceof Number n
                ? n.intValue()
                : (doc.get("quantity") instanceof Number n2 ? n2.intValue() : 0);
        d.setDonationQuantity(qty);
        d.setAvailableQuantity(doc.get("availableQuantity") instanceof Number n ? n.intValue() : qty);
        d.setUnit(doc.getString("unit"));
        d.setPickupLocation(doc.getString("pickupLocation"));
        d.setNotes(doc.getString("notes"));
        d.setDonationStatus(DonationStatus.fromString(doc.getString("status")));
        d.setDonationDate(doc.getString("donationDate"));
        d.setCreatedAt(parseDateTime(doc.getString("createdAt")));
        d.setUpdatedAt(parseDateTime(doc.getString("updatedAt")));
        String completed = doc.getString("completedAt");
        if (completed != null && !completed.isBlank()) {
            d.setCompletedAt(parseDateTime(completed));
        }
        return d;
    }

    private LocalDateTime parseDateTime(String iso) {
        if (iso == null || iso.isBlank()) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(iso);
        } catch (Exception ex) {
            return LocalDateTime.now();
        }
    }

    public void closeConnection() {
        foodManager.closeConnection();
        connection.closeConnection();
    }
}
