package com.smartfoodwaste.model;

import java.time.LocalDate;

/**
 * Supported date range presets for analytics and reporting.
 */
public enum DateRangePreset {
    ALL_TIME("All Time"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 Days"),
    LAST_30_DAYS("Last 30 Days"),
    LAST_90_DAYS("Last 90 Days"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom Date Range");

    private final String displayName;

    DateRangePreset(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public LocalDate resolveStartDate(LocalDate customStart) {
        LocalDate today = LocalDate.now();
        return switch (this) {
            case ALL_TIME -> LocalDate.of(2000, 1, 1);
            case TODAY -> today;
            case LAST_7_DAYS -> today.minusDays(6);
            case LAST_30_DAYS -> today.minusDays(29);
            case LAST_90_DAYS -> today.minusDays(89);
            case THIS_MONTH -> today.withDayOfMonth(1);
            case THIS_YEAR -> today.withDayOfYear(1);
            case CUSTOM -> customStart != null ? customStart : today.minusDays(29);
        };
    }

    public LocalDate resolveEndDate(LocalDate customEnd) {
        LocalDate today = LocalDate.now();
        if (this == CUSTOM && customEnd != null) {
            return customEnd;
        }
        return today;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
