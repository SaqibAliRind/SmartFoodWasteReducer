package com.smartfoodwaste.model;

import java.time.LocalDate;

/**
 * Filter criteria for analytics queries and report generation.
 */
public class AnalyticsFilter {

    private DateRangePreset preset = DateRangePreset.ALL_TIME;
    private LocalDate startDate;
    private LocalDate endDate;
    private String foodCategory = "All";
    private String foodStatus = "All";
    private String donationStatus = "All";
    private String wasteReason = "All";
    private String targetUsername; // Admin-only filter

    public AnalyticsFilter() {
        applyPreset(DateRangePreset.ALL_TIME, null, null);
    }

    public void applyPreset(DateRangePreset preset, LocalDate customStart, LocalDate customEnd) {
        this.preset = preset != null ? preset : DateRangePreset.ALL_TIME;
        LocalDate start = this.preset.resolveStartDate(customStart);
        LocalDate end = this.preset.resolveEndDate(customEnd);
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }
        this.startDate = start;
        this.endDate = end;
    }

    public DateRangePreset getPreset() { return preset; }
    public void setPreset(DateRangePreset preset) { this.preset = preset; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public String getFoodCategory() { return foodCategory; }
    public void setFoodCategory(String foodCategory) { this.foodCategory = foodCategory; }

    public String getFoodStatus() { return foodStatus; }
    public void setFoodStatus(String foodStatus) { this.foodStatus = foodStatus; }

    public String getDonationStatus() { return donationStatus; }
    public void setDonationStatus(String donationStatus) { this.donationStatus = donationStatus; }

    public String getWasteReason() { return wasteReason; }
    public void setWasteReason(String wasteReason) { this.wasteReason = wasteReason; }

    public String getTargetUsername() { return targetUsername; }
    public void setTargetUsername(String targetUsername) { this.targetUsername = targetUsername; }
}
