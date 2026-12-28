
package com.smartfoodwaste.service;

import com.smartfoodwaste.database.MongoDBConnection;
import com.mongodb.client.MongoCollection;
import org.bson.Document;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class SuggestionEngine {

    private MongoDBConnection connection;
    private MongoCollection<Document> foodCollection;

    public SuggestionEngine() {

        connection = new MongoDBConnection();

        foodCollection = connection.getDatabase()
                .getCollection("FoodItems");
    }

    // Generate Food Suggestions
    public void generateSuggestions() {

        LocalDate today = LocalDate.now();

        System.out.println("\n===== SMART FOOD SUGGESTIONS =====");

        for (Document food : foodCollection.find()) {

            String name = food.getString("name");
            String expiryDate = food.getString("expiryDate");

            LocalDate expiry = LocalDate.parse(expiryDate);

            long daysLeft = ChronoUnit.DAYS.between(today, expiry);

            System.out.println("\nFood: " + name);

            if (daysLeft < 0) {

                System.out.println("Suggestion: Do Not Consume! Food is Expired.");

            } else if (daysLeft == 0) {

                System.out.println("Suggestion: Use This Food Today!");

            } else if (daysLeft <= 3) {

                System.out.println("Suggestion: Use This Food Soon!");

                if (name.equalsIgnoreCase("Milk")) {

                    System.out.println("Idea: Make Milkshake or Tea.");

                } else if (name.equalsIgnoreCase("Bread")) {

                    System.out.println("Idea: Make Bread Toast or Sandwich.");

                } else if (name.equalsIgnoreCase("Vegetables")) {

                    System.out.println("Idea: Prepare Vegetable Soup.");

                } else {

                    System.out.println("Idea: Include this food in your next meal.");
                }

            } else {

                System.out.println("Suggestion: Food is Safe. Use Normally.");
            }
        }
    }

    // Close Connection
    public void closeConnection() {

        connection.closeConnection();
    }
}
