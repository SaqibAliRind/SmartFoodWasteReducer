package com.smartfoodwaste.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregated analytics snapshot computed from MongoDB records.
 */
public class AnalyticsData {

    private int totalFoodItems;
    private int totalFoodQuantity;
    private int availableQuantity;
    private int usedQuantity;
    private int wastedQuantity;
    private int donatedQuantity;

    private int freshCount;
    private int expiringSoonCount;
    private int urgentCount;
    private int expiredCount;

    private int totalDonations;
    private int activeDonations;
    private int pendingRequests;
    private int acceptedDonations;
    private int completedDonations;
    private int cancelledDonations;

    private int totalWasteRecords;
    private int totalWasteRecordQuantity;
    private BigDecimal totalEstimatedLoss = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private BigDecimal totalInventoryValue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private BigDecimal totalDonationValue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private long totalRegisteredUsers;

    private Map<String, Integer> quantityByCategory = new LinkedHashMap<>();
    private Map<String, Integer> conditionDistribution = new LinkedHashMap<>();
    private Map<String, Integer> expiryDistribution = new LinkedHashMap<>();
    private Map<String, Integer> donationStatusDistribution = new LinkedHashMap<>();
    private Map<String, Integer> wasteByReason = new LinkedHashMap<>();
    private Map<String, Integer> wasteByCategory = new LinkedHashMap<>();
    private Map<String, BigDecimal> monthlyWasteLoss = new LinkedHashMap<>();
    private Map<String, Integer> monthlyDonations = new LinkedHashMap<>();

    private List<FoodItem> filteredFoods = List.of();
    private List<Donation> filteredDonations = List.of();
    private List<WasteRecord> filteredWaste = List.of();

    public double getUtilizationPercentage() {
        if (totalFoodQuantity <= 0) return 0.0;
        return Math.round((usedQuantity * 1000.0) / totalFoodQuantity) / 10.0;
    }

    public double getDonationCompletionRate() {
        if (totalDonations <= 0) return 0.0;
        return Math.round((completedDonations * 1000.0) / totalDonations) / 10.0;
    }

    public int getTotalFoodItems() { return totalFoodItems; }
    public void setTotalFoodItems(int totalFoodItems) { this.totalFoodItems = totalFoodItems; }

    public int getTotalFoodQuantity() { return totalFoodQuantity; }
    public void setTotalFoodQuantity(int totalFoodQuantity) { this.totalFoodQuantity = totalFoodQuantity; }

    public int getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(int availableQuantity) { this.availableQuantity = availableQuantity; }

    public int getUsedQuantity() { return usedQuantity; }
    public void setUsedQuantity(int usedQuantity) { this.usedQuantity = usedQuantity; }

    public int getWastedQuantity() { return wastedQuantity; }
    public void setWastedQuantity(int wastedQuantity) { this.wastedQuantity = wastedQuantity; }

    public int getDonatedQuantity() { return donatedQuantity; }
    public void setDonatedQuantity(int donatedQuantity) { this.donatedQuantity = donatedQuantity; }

    public int getFreshCount() { return freshCount; }
    public void setFreshCount(int freshCount) { this.freshCount = freshCount; }

    public int getExpiringSoonCount() { return expiringSoonCount; }
    public void setExpiringSoonCount(int expiringSoonCount) { this.expiringSoonCount = expiringSoonCount; }

    public int getUrgentCount() { return urgentCount; }
    public void setUrgentCount(int urgentCount) { this.urgentCount = urgentCount; }

    public int getExpiredCount() { return expiredCount; }
    public void setExpiredCount(int expiredCount) { this.expiredCount = expiredCount; }

    public int getTotalDonations() { return totalDonations; }
    public void setTotalDonations(int totalDonations) { this.totalDonations = totalDonations; }

    public int getActiveDonations() { return activeDonations; }
    public void setActiveDonations(int activeDonations) { this.activeDonations = activeDonations; }

    public int getPendingRequests() { return pendingRequests; }
    public void setPendingRequests(int pendingRequests) { this.pendingRequests = pendingRequests; }

    public int getAcceptedDonations() { return acceptedDonations; }
    public void setAcceptedDonations(int acceptedDonations) { this.acceptedDonations = acceptedDonations; }

    public int getCompletedDonations() { return completedDonations; }
    public void setCompletedDonations(int completedDonations) { this.completedDonations = completedDonations; }

    public int getCancelledDonations() { return cancelledDonations; }
    public void setCancelledDonations(int cancelledDonations) { this.cancelledDonations = cancelledDonations; }

    public int getTotalWasteRecords() { return totalWasteRecords; }
    public void setTotalWasteRecords(int totalWasteRecords) { this.totalWasteRecords = totalWasteRecords; }

    public int getTotalWasteRecordQuantity() { return totalWasteRecordQuantity; }
    public void setTotalWasteRecordQuantity(int totalWasteRecordQuantity) { this.totalWasteRecordQuantity = totalWasteRecordQuantity; }

    public BigDecimal getTotalEstimatedLoss() { return totalEstimatedLoss; }
    public void setTotalEstimatedLoss(BigDecimal totalEstimatedLoss) { this.totalEstimatedLoss = totalEstimatedLoss; }

    public BigDecimal getTotalInventoryValue() { return totalInventoryValue; }
    public void setTotalInventoryValue(BigDecimal totalInventoryValue) { this.totalInventoryValue = totalInventoryValue; }

    public BigDecimal getTotalDonationValue() { return totalDonationValue; }
    public void setTotalDonationValue(BigDecimal totalDonationValue) { this.totalDonationValue = totalDonationValue; }

    public long getTotalRegisteredUsers() { return totalRegisteredUsers; }
    public void setTotalRegisteredUsers(long totalRegisteredUsers) { this.totalRegisteredUsers = totalRegisteredUsers; }

    public Map<String, Integer> getQuantityByCategory() { return quantityByCategory; }
    public void setQuantityByCategory(Map<String, Integer> quantityByCategory) { this.quantityByCategory = quantityByCategory; }

    public Map<String, Integer> getConditionDistribution() { return conditionDistribution; }
    public void setConditionDistribution(Map<String, Integer> conditionDistribution) { this.conditionDistribution = conditionDistribution; }

    public Map<String, Integer> getExpiryDistribution() { return expiryDistribution; }
    public void setExpiryDistribution(Map<String, Integer> expiryDistribution) { this.expiryDistribution = expiryDistribution; }

    public Map<String, Integer> getDonationStatusDistribution() { return donationStatusDistribution; }
    public void setDonationStatusDistribution(Map<String, Integer> donationStatusDistribution) { this.donationStatusDistribution = donationStatusDistribution; }

    public Map<String, Integer> getWasteByReason() { return wasteByReason; }
    public void setWasteByReason(Map<String, Integer> wasteByReason) { this.wasteByReason = wasteByReason; }

    public Map<String, Integer> getWasteByCategory() { return wasteByCategory; }
    public void setWasteByCategory(Map<String, Integer> wasteByCategory) { this.wasteByCategory = wasteByCategory; }

    public Map<String, BigDecimal> getMonthlyWasteLoss() { return monthlyWasteLoss; }
    public void setMonthlyWasteLoss(Map<String, BigDecimal> monthlyWasteLoss) { this.monthlyWasteLoss = monthlyWasteLoss; }

    public Map<String, Integer> getMonthlyDonations() { return monthlyDonations; }
    public void setMonthlyDonations(Map<String, Integer> monthlyDonations) { this.monthlyDonations = monthlyDonations; }

    public List<FoodItem> getFilteredFoods() { return filteredFoods; }
    public void setFilteredFoods(List<FoodItem> filteredFoods) { this.filteredFoods = filteredFoods; }

    public List<Donation> getFilteredDonations() { return filteredDonations; }
    public void setFilteredDonations(List<Donation> filteredDonations) { this.filteredDonations = filteredDonations; }

    public List<WasteRecord> getFilteredWaste() { return filteredWaste; }
    public void setFilteredWaste(List<WasteRecord> filteredWaste) { this.filteredWaste = filteredWaste; }
}
