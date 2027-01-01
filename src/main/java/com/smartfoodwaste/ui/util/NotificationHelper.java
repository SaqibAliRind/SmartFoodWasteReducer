package com.smartfoodwaste.ui.util;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.manager.SettingsManager;
import com.smartfoodwaste.model.AppSettings;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.RecipeSuggestion;
import com.smartfoodwaste.service.ExpiryChecker;
import com.smartfoodwaste.service.RecipeSuggestionEngine;

import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Generates owner-scoped, deduplicated four-tier expiry notifications.
 */
public final class NotificationHelper {

    private static final Set<String> SENT_SESSION_KEYS = new HashSet<>();

    private NotificationHelper() {
    }

    public static boolean isCategoryEnabled(AppSettings settings, String category) {
        if (settings == null) {
            return true;
        }
        if (!settings.isNotificationsEnabled()) {
            return false;
        }
        return switch (category == null ? "" : category.toLowerCase()) {
            case "expiry" -> settings.isExpiryNotifications();
            case "donation" -> settings.isDonationNotifications();
            case "recipe" -> settings.isRecipeNotifications();
            case "shopping" -> settings.isShoppingNotifications();
            default -> true;
        };
    }

    public static boolean isCategoryEnabled(String category) {
        if (!UserSession.isLoggedIn()) {
            return false;
        }
        SettingsManager sm = new SettingsManager();
        try {
            return isCategoryEnabled(sm.loadMySettings(), category);
        } catch (Exception ex) {
            return true;
        } finally {
            sm.closeConnection();
        }
    }

    public static String buildExpirySummary() {
        if (!UserSession.isLoggedIn() || UserSession.isFoodDonor() || !isCategoryEnabled("expiry")) {
            return null;
        }
        int expired = 0;
        int urgent = 0;
        int soon = 0;

        FoodManager manager = new FoodManager();
        try {
            List<FoodItem> items = manager.getAllFood();
            for (FoodItem item : items) {
                ExpiryStatus st = ExpiryChecker.getExpiryStatus(item);
                if (st == ExpiryStatus.EXPIRED) {
                    expired++;
                } else if (st == ExpiryStatus.URGENT) {
                    urgent++;
                } else if (st == ExpiryStatus.EXPIRING_SOON) {
                    soon++;
                }
            }
        } finally {
            manager.closeConnection();
        }

        if (expired == 0 && urgent == 0 && soon == 0) {
            return null;
        }
        return "Expired: " + expired + " | Urgent (0-2d): " + urgent + " | Expiring Soon (3-7d): " + soon;
    }

    /**
     * Builds a role-scoped summary of pending/accepted donation activity without exposing private data.
     */
    public static String buildDonationNotificationSummary() {
        if (!UserSession.isLoggedIn() || !isCategoryEnabled("donation")) {
            return null;
        }
        DonationManager manager = new DonationManager();
        try {
            if (UserSession.isFoodDonor()) {
                long pending = manager.getMyDonations().stream()
                        .filter(d -> d.getDonationStatus() == DonationStatus.REQUESTED)
                        .count();
                return pending > 0 ? "You have " + pending + " incoming donation request(s) awaiting review." : null;
            }
            if (UserSession.isRegularUser()) {
                long accepted = manager.getMyRequests().stream()
                        .filter(d -> d.getDonationStatus() == DonationStatus.ACCEPTED)
                        .count();
                return accepted > 0 ? "You have " + accepted + " accepted donation request(s) ready for pickup." : null;
            }
            if (UserSession.isAdmin()) {
                long pending = manager.getAllDonations().stream()
                        .filter(d -> d.getDonationStatus() == DonationStatus.REQUESTED)
                        .count();
                return pending > 0 ? "System has " + pending + " pending donation request(s)." : null;
            }
            return null;
        } catch (Exception ex) {
            return null;
        } finally {
            manager.closeConnection();
        }
    }

    /**
     * Sends a deduplicated per-session desktop notification for a donation lifecycle event.
     */
    public static void notifyDonationEvent(String eventKey, String title, String message) {
        if (message == null || !UserSession.isLoggedIn() || !isCategoryEnabled("donation")) {
            return;
        }
        String dedupKey = "DON|" + UserSession.getCurrentUser().getUsername() + "|" + eventKey;
        synchronized (SENT_SESSION_KEYS) {
            if (!SENT_SESSION_KEYS.add(dedupKey)) {
                return;
            }
        }
        notifyDesktopIfSupported(title, message);
    }

    /**
     * Builds a role-scoped summary when near-expiry ingredients can be used in suggested recipes.
     */
    public static String buildRecipeNotificationSummary() {
        if (!UserSession.isLoggedIn() || !isCategoryEnabled("recipe")) {
            return null;
        }
        RecipeSuggestionEngine engine = new RecipeSuggestionEngine();
        try {
            List<RecipeSuggestion> suggestions = engine.getScoredSuggestions();
            long expiryMatches = suggestions.stream().filter(s -> s.getExpiringMatchedCount() > 0).count();
            if (expiryMatches > 0) {
                return expiryMatches + " recipe suggestion(s) can use ingredients approaching expiry!";
            }
            if (!suggestions.isEmpty()) {
                return suggestions.size() + " smart recipe suggestion(s) matched to your inventory.";
            }
            return null;
        } catch (Exception ex) {
            return null;
        } finally {
            engine.closeConnection();
        }
    }

    /**
     * Sends a deduplicated per-session desktop notification for recipe or shopping list events.
     */
    public static void notifyRecipeOrShoppingEvent(String eventKey, String title, String message) {
        if (message == null || !UserSession.isLoggedIn()) {
            return;
        }
        boolean isShopping = eventKey != null && (eventKey.startsWith("PURCHASED") || eventKey.startsWith("ADD_MISSING"));
        if (!isCategoryEnabled(isShopping ? "shopping" : "recipe")) {
            return;
        }
        String dedupKey = "P6|" + UserSession.getCurrentUser().getUsername() + "|" + eventKey;
        synchronized (SENT_SESSION_KEYS) {
            if (!SENT_SESSION_KEYS.add(dedupKey)) {
                return;
            }
        }
        notifyDesktopIfSupported(title, message);
    }

    public static void notifyDesktopOncePerSession(String title, String message) {
        if (message == null || !UserSession.isLoggedIn()) {
            return;
        }
        String key = UserSession.getCurrentUser().getUsername() + "|" + message;
        synchronized (SENT_SESSION_KEYS) {
            if (!SENT_SESSION_KEYS.add(key)) {
                return;
            }
        }
        notifyDesktopIfSupported(title, message);
    }

    public static void notifyDesktopIfSupported(String title, String message) {
        if (message == null || !SystemTray.isSupported()) {
            return;
        }
        try {
            SystemTray tray = SystemTray.getSystemTray();
            Image image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            TrayIcon trayIcon = new TrayIcon(image, "Smart Food Waste Reducer");
            trayIcon.setImageAutoSize(true);
            tray.add(trayIcon);
            trayIcon.displayMessage(title, message, TrayIcon.MessageType.WARNING);
        } catch (Exception ignored) {
        }
    }
}
