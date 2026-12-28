
package com.smartfoodwaste.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class MongoDBConnection {

    private MongoClient mongoClient;
    private MongoDatabase database;

    public MongoDBConnection() {

        try {
            Properties properties = new Properties();

            properties.load(new FileInputStream(".env"));

            String uri = properties.getProperty("MONGODB_URI");
            String databaseName = properties.getProperty("MONGODB_DATABASE");

            // Check if MongoDB URI is loaded
            System.out.println("URI loaded: " + (uri != null));

            // Check if URI starts correctly
            System.out.println("URI valid start: " + (uri != null &&
                    (uri.startsWith("mongodb+srv://") ||
                    uri.startsWith("mongodb://"))));

            mongoClient = MongoClients.create(uri);

            database = mongoClient.getDatabase(databaseName);

            System.out.println("MongoDB Connection Created!");

        } catch (IOException e) {
            System.out.println("Configuration File Error: " + e.getMessage());
        }
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    public void closeConnection() {
        if (mongoClient != null) {
            mongoClient.close();
            System.out.println("MongoDB Connection Closed!");
        }
    }
}
