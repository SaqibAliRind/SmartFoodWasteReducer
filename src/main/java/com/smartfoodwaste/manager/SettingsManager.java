package com.smartfoodwaste.manager;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.smartfoodwaste.database.MongoDBConnection;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.AppSettings;
import org.bson.Document;

import java.time.Instant;
import java.util.List;

/**
 * Persists and retrieves per-user application settings from MongoDB UserSettings collection.
 */
public class SettingsManager {

    private static final List<String> VALID_DATE_FORMATS = List.of("yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy");
    private static final List<String> VALID_TIME_FORMATS = List.of("hh:mm:ss a", "HH:mm:ss");

    private final MongoDBConnection connection;
    private final MongoCollection<Document> settingsCollection;

    public SettingsManager() {
        this.connection = new MongoDBConnection();
        MongoDatabase db = connection.getDatabase();
        this.settingsCollection = db.getCollection("UserSettings");
    }

    public AppSettings loadMySettings() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        String username = UserSession.getCurrentUser().getUsername();
        Document doc = settingsCollection.find(Filters.eq("ownerUsername", username)).first();
        if (doc == null) {
            return AppSettings.defaultsFor(username);
        }
        return mapDocument(doc);
    }

    public AppSettings loadSettingsForOwner(String requestedUsername) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        String authenticated = UserSession.getCurrentUser().getUsername();
        if (!authenticated.equals(requestedUsername)) {
            throw new SecurityException("Access Denied! You cannot access another user's settings.");
        }
        return loadMySettings();
    }

    public AppSettings saveMySettings(AppSettings settings) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (settings == null) {
            throw new IllegalArgumentException("Settings cannot be null.");
        }
        String authenticated = UserSession.getCurrentUser().getUsername();
        if (settings.getOwnerUsername() != null
                && !settings.getOwnerUsername().isBlank()
                && !authenticated.equals(settings.getOwnerUsername())) {
            throw new SecurityException("Access Denied! You cannot modify another user's settings.");
        }
        if (!VALID_DATE_FORMATS.contains(settings.getDateFormat())) {
            throw new IllegalArgumentException("Unsupported date format: " + settings.getDateFormat());
        }
        if (!VALID_TIME_FORMATS.contains(settings.getTimeFormat())) {
            throw new IllegalArgumentException("Unsupported time format: " + settings.getTimeFormat());
        }

        settings.setOwnerUsername(authenticated);
        settings.setUpdatedAt(Instant.now());

        settingsCollection.replaceOne(
                Filters.eq("ownerUsername", authenticated),
                toDocument(settings),
                new ReplaceOptions().upsert(true)
        );
        return settings;
    }

    public AppSettings resetToDefaults() {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        AppSettings defaults = AppSettings.defaultsFor(UserSession.getCurrentUser().getUsername());
        return saveMySettings(defaults);
    }

    private Document toDocument(AppSettings s) {
        return new Document()
                .append("ownerUsername", s.getOwnerUsername())
                .append("darkTheme", s.isDarkTheme())
                .append("notificationsEnabled", s.isNotificationsEnabled())
                .append("expiryNotifications", s.isExpiryNotifications())
                .append("donationNotifications", s.isDonationNotifications())
                .append("recipeNotifications", s.isRecipeNotifications())
                .append("shoppingNotifications", s.isShoppingNotifications())
                .append("dateFormat", s.getDateFormat())
                .append("timeFormat", s.getTimeFormat())
                .append("preferredUnit", s.getPreferredUnit())
                .append("autoRefreshDashboard", s.isAutoRefreshDashboard())
                .append("updatedAt", s.getUpdatedAt() != null ? s.getUpdatedAt().toString() : Instant.now().toString());
    }

    private AppSettings mapDocument(Document doc) {
        AppSettings s = new AppSettings();
        s.setOwnerUsername(doc.getString("ownerUsername"));
        s.setDarkTheme(Boolean.TRUE.equals(doc.getBoolean("darkTheme")));
        s.setNotificationsEnabled(!Boolean.FALSE.equals(doc.getBoolean("notificationsEnabled")));
        s.setExpiryNotifications(!Boolean.FALSE.equals(doc.getBoolean("expiryNotifications")));
        s.setDonationNotifications(!Boolean.FALSE.equals(doc.getBoolean("donationNotifications")));
        s.setRecipeNotifications(!Boolean.FALSE.equals(doc.getBoolean("recipeNotifications")));
        s.setShoppingNotifications(!Boolean.FALSE.equals(doc.getBoolean("shoppingNotifications")));
        s.setDateFormat(doc.getString("dateFormat"));
        s.setTimeFormat(doc.getString("timeFormat"));
        s.setPreferredUnit(doc.getString("preferredUnit"));
        s.setAutoRefreshDashboard(!Boolean.FALSE.equals(doc.getBoolean("autoRefreshDashboard")));
        return s;
    }

    public void closeConnection() {
        connection.closeConnection();
    }
}
