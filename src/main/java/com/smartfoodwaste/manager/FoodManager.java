
package com.smartfoodwaste.manager;

import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.main.UserSession;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;

import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

public class FoodManager {

    private MongoDBConnection connection;
    private MongoCollection<Document> foodCollection;

    public FoodManager() {

        connection = new MongoDBConnection();

        MongoDatabase database = connection.getDatabase();

        foodCollection = database.getCollection("FoodItems");
    }

    // Check Admin Permission
    private void requireAdmin() {

        if (!UserSession.isAdmin()) {
            throw new SecurityException(
                    "Access Denied! Only Admin can perform this operation."
            );
        }
    }

    // Add Food - Admin Only
    public void addFood(FoodItem food) {

        requireAdmin();

        if (foodCollection.countDocuments(
                Filters.eq("id", food.getId())) > 0) {

            throw new IllegalArgumentException(
                    "Food ID already exists!"
            );
        }

        Document document = new Document();

        document.append("id", food.getId());
        document.append("name", food.getName());
        document.append("category", food.getCategory());
        document.append("quantity", food.getQuantity());
        document.append("expiryDate", food.getExpiryDate());
        document.append("status", food.getStatus());
        if (food.getIcon() != null && !food.getIcon().isBlank()) {
            document.append("icon", food.getIcon());
        }

        foodCollection.insertOne(document);

        System.out.println("Food Added Successfully!");
    }

    // View Food - All Logged-in Users
    public void viewFood() {

        for (Document food : foodCollection.find()) {
            System.out.println(food.toJson());
        }
    }

    // Get All Food - All Logged-in Users
    public List<FoodItem> getAllFood() {

        List<FoodItem> foodList = new ArrayList<>();

        for (Document document : foodCollection.find()) {

            FoodItem food = new FoodItem(
                    document.getString("id"),
                    document.getString("name"),
                    document.getString("category"),
                    document.getInteger("quantity"),
                    document.getString("expiryDate"),
                    document.getString("status"),
                    document.getString("icon")
            );

            foodList.add(food);
        }

        return foodList;
    }

    // Update Food - Admin Only
    public void updateFood(String id, int newQuantity) {

        requireAdmin();

        var result = foodCollection.updateOne(
                Filters.eq("id", id),
                Updates.set("quantity", newQuantity)
        );

        if (result.getMatchedCount() == 0) {
            throw new IllegalArgumentException("Food ID not found!");
        }

        System.out.println("Food Updated Successfully!");
    }

    // Update Full Food Details - Admin Only
    public void updateFoodItem(FoodItem food) {

        requireAdmin();

        var result = foodCollection.updateOne(
                Filters.eq("id", food.getId()),
                Updates.combine(
                        Updates.set("name", food.getName()),
                        Updates.set("category", food.getCategory()),
                        Updates.set("quantity", food.getQuantity()),
                        Updates.set("expiryDate", food.getExpiryDate()),
                        Updates.set("status", food.getStatus()),
                        Updates.set("icon", food.getIcon())
                )
        );

        if (result.getMatchedCount() == 0) {
            throw new IllegalArgumentException("Food ID not found!");
        }

        System.out.println("Food Item Updated Successfully!");
    }

    // Delete Food - Admin Only
    public void deleteFood(String id) {

        requireAdmin();

        var result = foodCollection.deleteOne(
                Filters.eq("id", id)
        );

        if (result.getDeletedCount() == 0) {
            throw new IllegalArgumentException("Food ID not found!");
        }

        System.out.println("Food Deleted Successfully!");
    }

    // Close MongoDB Connection
    public void closeConnection() {

        connection.closeConnection();
    }
}
