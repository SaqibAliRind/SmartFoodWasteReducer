
package com.smartfoodwaste.manager;

import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.main.UserSession;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;

import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

public class DonationManager {

    private MongoDBConnection connection;
    private MongoCollection<Document> donationCollection;

    public DonationManager() {

        connection = new MongoDBConnection();

        MongoDatabase database = connection.getDatabase();

        donationCollection = database.getCollection("Donations");
    }

    // Check Admin Permission
    private void requireAdmin() {

        if (!UserSession.isAdmin()) {
            throw new SecurityException(
                    "Access Denied! Only Admin can view donation history."
            );
        }
    }

    // Add Donation - All Logged-in Users
    public void addDonation(Donation donation) {

        if (!UserSession.isLoggedIn()) {
            throw new SecurityException(
                    "Please login first to add a donation."
            );
        }

        if (donationCollection.countDocuments(
                Filters.eq("donationId", donation.getDonationId())) > 0) {

            throw new IllegalArgumentException(
                    "Donation ID already exists!"
            );
        }

        Document document = new Document();

        document.append("donationId", donation.getDonationId());
        document.append("foodName", donation.getFoodName());
        document.append("donorName", donation.getDonorName());
        document.append("donorContact", donation.getDonorContact());
        document.append("quantity", donation.getQuantity());
        document.append("donationDate", donation.getDonationDate());
        document.append("status", donation.getStatus());

        donationCollection.insertOne(document);

        System.out.println("Donation Added Successfully!");
    }

    // View All Donations - Admin Only
    public List<Donation> getAllDonations() {

        requireAdmin();

        List<Donation> donationList = new ArrayList<>();

        for (Document document : donationCollection.find()) {

            Donation donation = new Donation(
                    document.getString("donationId"),
                    document.getString("foodName"),
                    document.getString("donorName"),
                    document.getString("donorContact"),
                    document.getInteger("quantity"),
                    document.getString("donationDate"),
                    document.getString("status")
            );

            donationList.add(donation);
        }

        return donationList;
    }

    // Update Donation Status - Admin Only
    public void updateDonationStatus(String donationId, String newStatus) {

        requireAdmin();

        var result = donationCollection.updateOne(
                Filters.eq("donationId", donationId),
                Updates.set("status", newStatus)
        );

        if (result.getMatchedCount() == 0) {
            throw new IllegalArgumentException("Donation ID not found!");
        }
    }

    // Close MongoDB Connection
    public void closeConnection() {

        connection.closeConnection();
    }
}
