package com.smartfoodwaste.ui.util;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;

import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Sends a desktop system tray notification when expired or expiring-soon items exist.
 */
public final class NotificationHelper {

    private NotificationHelper() {
    }

    public static String buildExpirySummary() {
        int expired = 0;
        int expiringSoon = 0;
        LocalDate today = LocalDate.now();

        FoodManager manager = new FoodManager();
        try {
            List<FoodItem> items = manager.getAllFood();
            for (FoodItem item : items) {
                try {
                    long daysLeft = ChronoUnit.DAYS.between(today, LocalDate.parse(item.getExpiryDate()));
                    if (daysLeft < 0) {
                        expired++;
                    } else if (daysLeft <= 3) {
                        expiringSoon++;
                    }
                } catch (Exception ignored) {
                }
            }
        } finally {
            manager.closeConnection();
        }

        if (expired == 0 && expiringSoon == 0) {
            return null;
        }
        return "Expired: " + expired + " item(s) | Expiring within 3 days: " + expiringSoon + " item(s).";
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
            // Desktop tray notifications are best-effort across OS environments.
        }
    }
}
