
package com.smartfoodwaste.service;

import com.smartfoodwaste.database.MongoDBConnection;
import com.mongodb.client.MongoCollection;
import org.bson.Document;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;


public class ExpiryChecker {

    private MongoDBConnection connection;
    private MongoCollection<Document> foodCollection;

    public ExpiryChecker() {

        connection = new MongoDBConnection();

        foodCollection = connection.getDatabase()
                .getCollection("FoodItems");
    }

    // Check Food Expiry
    public void checkExpiry() {

        LocalDate today = LocalDate.now();

        System.out.println("\n===== FOOD EXPIRY REPORT =====");

        for (Document food : foodCollection.find()) {

            String expiryDate = food.getString("expiryDate");

            LocalDate expiry = LocalDate.parse(expiryDate);

            long daysLeft = ChronoUnit.DAYS.between(today, expiry);

            String name = food.getString("name");

            System.out.println("\nFood Name: " + name);
            System.out.println("Expiry Date: " + expiryDate);

            if (daysLeft < 0) {

                System.out.println("Status: EXPIRED!");

            } else if (daysLeft == 0) {

                System.out.println("Warning: Expires Today!");

            } else if (daysLeft <= 3) {

                System.out.println("Warning: Expires Soon!");
                System.out.println("Days Left: " + daysLeft);

            } else {

                System.out.println("Status: Safe to Use");
                System.out.println("Days Left: " + daysLeft);
            }
        }
    }

    // Close Connection
    public void closeConnection() {

        connection.closeConnection();
    }
}
