package com.smartfoodwaste.service;

import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodItem;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Four-tier food expiry calculator using LocalDate and ChronoUnit.
 */
public final class ExpiryChecker {

    private ExpiryChecker() {
    }

    public static long getDaysRemaining(FoodItem food) {
        return getDaysRemaining(food != null ? food.getExpiryLocalDate() : null, LocalDate.now());
    }

    public static long getDaysRemaining(LocalDate expiryDate, LocalDate today) {
        if (expiryDate == null || today == null) {
            return Long.MAX_VALUE;
        }
        return ChronoUnit.DAYS.between(today, expiryDate);
    }

    public static ExpiryStatus getExpiryStatus(FoodItem food) {
        return getExpiryStatus(food != null ? food.getExpiryLocalDate() : null, LocalDate.now());
    }

    public static ExpiryStatus getExpiryStatus(LocalDate expiryDate, LocalDate today) {
        long days = getDaysRemaining(expiryDate, today);
        if (days < 0) {
            return ExpiryStatus.EXPIRED;
        }
        if (days <= 2) {
            return ExpiryStatus.URGENT;
        }
        if (days <= 7) {
            return ExpiryStatus.EXPIRING_SOON;
        }
        return ExpiryStatus.FRESH;
    }

    public static String getExpiryLabel(FoodItem food) {
        return getExpiryLabel(food != null ? food.getExpiryLocalDate() : null, LocalDate.now());
    }

    public static String getExpiryLabel(LocalDate expiryDate, LocalDate today) {
        long days = getDaysRemaining(expiryDate, today);
        if (days < 0) {
            return "Expired";
        }
        if (days == 0) {
            return "Expires Today";
        }
        if (days <= 2) {
            return "Urgent";
        }
        if (days <= 7) {
            return "Expiring Soon";
        }
        return "Fresh";
    }

    public static boolean isExpired(FoodItem food) {
        return getExpiryStatus(food) == ExpiryStatus.EXPIRED;
    }

    public static boolean isUrgent(FoodItem food) {
        return getExpiryStatus(food) == ExpiryStatus.URGENT;
    }

    public static boolean isExpiringSoon(FoodItem food) {
        return getExpiryStatus(food) == ExpiryStatus.EXPIRING_SOON;
    }
}
