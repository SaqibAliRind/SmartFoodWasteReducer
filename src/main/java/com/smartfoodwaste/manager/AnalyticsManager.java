package com.smartfoodwaste.manager;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.AnalyticsData;
import com.smartfoodwaste.model.AnalyticsFilter;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.DonationStatus;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.WasteRecord;
import com.smartfoodwaste.service.ExpiryChecker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Computes role-scoped, date-filtered analytics from real MongoDB collections.
 */
public class AnalyticsManager {

    private final FoodManager foodManager;
    private final DonationManager donationManager;
    private final WasteManager wasteManager;

    public AnalyticsManager() {
        this.foodManager = new FoodManager();
        this.donationManager = new DonationManager();
        this.wasteManager = new WasteManager();
    }

    public AnalyticsData loadAnalytics(AnalyticsFilter filter) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        AnalyticsFilter effective = filter != null ? filter : new AnalyticsFilter();
        if (effective.getTargetUsername() != null
                && !effective.getTargetUsername().isBlank()
                && !"All".equalsIgnoreCase(effective.getTargetUsername())
                && !UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admins can filter analytics by another user.");
        }

        String currentUsername = UserSession.getCurrentUser().getUsername();
        List<FoodItem> rawFoods = loadScopedFoods(currentUsername, effective);
        List<Donation> rawDonations = loadScopedDonations(effective);
        List<WasteRecord> rawWaste = loadScopedWaste(effective);

        long userCount = 0;
        if (UserSession.isAdmin()) {
            UserManager um = new UserManager();
            try {
                userCount = um.getAllUsers().size();
            } finally {
                um.closeConnection();
            }
        }

        return computeAnalytics(rawFoods, rawDonations, rawWaste, userCount, effective);
    }

    /**
     * Pure computation method (also directly testable with isolated datasets).
     */
    public AnalyticsData computeAnalytics(List<FoodItem> rawFoods,
                                          List<Donation> rawDonations,
                                          List<WasteRecord> rawWaste,
                                          long totalUsers,
                                          AnalyticsFilter filter) {
        AnalyticsFilter f = filter != null ? filter : new AnalyticsFilter();
        LocalDate start = f.getStartDate() != null ? f.getStartDate() : LocalDate.of(2000, 1, 1);
        LocalDate end = f.getEndDate() != null ? f.getEndDate() : LocalDate.now();
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }

        AnalyticsData data = new AnalyticsData();
        data.setTotalRegisteredUsers(totalUsers);

        // 1. Filter and aggregate FoodItems
        List<FoodItem> foods = new ArrayList<>();
        Map<String, String> foodCategoryMap = new LinkedHashMap<>();
        Map<String, BigDecimal> foodPriceMap = new LinkedHashMap<>();
        for (FoodItem item : rawFoods) {
            if (item.getId() != null) {
                foodCategoryMap.put(item.getId(), item.getCategory() != null ? item.getCategory() : "Other");
                foodPriceMap.put(item.getId(), item.getPurchasePrice() != null ? item.getPurchasePrice() : BigDecimal.ZERO);
            }
            LocalDate itemDate = item.getPurchaseDate() != null
                    ? item.getPurchaseDate()
                    : (item.getCreatedAt() != null ? LocalDate.ofInstant(item.getCreatedAt(), ZoneId.systemDefault()) : LocalDate.now());
            if (itemDate.isBefore(start) || itemDate.isAfter(end)) {
                continue;
            }
            if (isFilterSet(f.getFoodCategory()) && !f.getFoodCategory().equalsIgnoreCase(item.getCategory())) {
                continue;
            }
            if (isFilterSet(f.getFoodStatus()) && !f.getFoodStatus().equalsIgnoreCase(item.getStatus())) {
                continue;
            }
            foods.add(item);
        }

        int totalQty = 0;
        int availQty = 0;
        int usedQty = 0;
        int wastedQty = 0;
        int fresh = 0, soon = 0, urgent = 0, expired = 0;
        BigDecimal inventoryValue = BigDecimal.ZERO;
        Map<String, Integer> catQty = new TreeMap<>();
        Map<String, Integer> condDist = new LinkedHashMap<>();

        for (FoodItem item : foods) {
            int qty = Math.max(0, item.getQuantity());
            totalQty += qty;

            String st = item.getStatus() != null ? item.getStatus() : "Available";
            if ("Available".equalsIgnoreCase(st)) availQty += qty;
            else if ("Used".equalsIgnoreCase(st)) usedQty += qty;
            else if ("Wasted".equalsIgnoreCase(st)) wastedQty += qty;

            ExpiryStatus es = ExpiryChecker.getExpiryStatus(item);
            switch (es) {
                case FRESH -> fresh++;
                case EXPIRING_SOON -> soon++;
                case URGENT -> urgent++;
                case EXPIRED -> expired++;
            }

            if (item.getPurchasePrice() != null && item.getPurchasePrice().compareTo(BigDecimal.ZERO) > 0) {
                inventoryValue = inventoryValue.add(item.getPurchasePrice().multiply(BigDecimal.valueOf(qty)));
            }

            String cat = (item.getCategory() == null || item.getCategory().isBlank()) ? "Other" : item.getCategory();
            catQty.put(cat, catQty.getOrDefault(cat, 0) + qty);

            String cond = item.getFoodCondition() != null ? item.getFoodCondition().getDisplayName() : "Good";
            condDist.put(cond, condDist.getOrDefault(cond, 0) + 1);
        }

        data.setFilteredFoods(foods);
        data.setTotalFoodItems(foods.size());
        data.setTotalFoodQuantity(totalQty);
        data.setAvailableQuantity(availQty);
        data.setUsedQuantity(usedQty);
        data.setWastedQuantity(wastedQty);
        data.setFreshCount(fresh);
        data.setExpiringSoonCount(soon);
        data.setUrgentCount(urgent);
        data.setExpiredCount(expired);
        data.setTotalInventoryValue(inventoryValue.setScale(2, RoundingMode.HALF_UP));
        data.setQuantityByCategory(catQty);
        data.setConditionDistribution(condDist);

        Map<String, Integer> expiryDist = new LinkedHashMap<>();
        expiryDist.put("Fresh", fresh);
        expiryDist.put("Expiring Soon", soon);
        expiryDist.put("Urgent", urgent);
        expiryDist.put("Expired", expired);
        data.setExpiryDistribution(expiryDist);

        // 2. Filter and aggregate Donations
        List<Donation> donations = new ArrayList<>();
        int activeDon = 0, pendingReq = 0, acceptedDon = 0, completedDon = 0, cancelledDon = 0, donatedQty = 0;
        BigDecimal donationVal = BigDecimal.ZERO;
        Map<String, Integer> donStatusDist = new LinkedHashMap<>();
        Map<String, Integer> monthlyDon = new TreeMap<>();
        DateTimeFormatter ymFmt = DateTimeFormatter.ofPattern("yyyy-MM");

        for (Donation d : rawDonations) {
            LocalDate dDate = d.getCreatedAt() != null ? d.getCreatedAt().toLocalDate() : LocalDate.now();
            if (dDate.isBefore(start) || dDate.isAfter(end)) {
                continue;
            }
            if (isFilterSet(f.getDonationStatus()) && !f.getDonationStatus().equalsIgnoreCase(d.getStatus())) {
                continue;
            }
            donations.add(d);

            DonationStatus ds = d.getDonationStatus();
            if (ds.isActiveReservation()) activeDon++;
            if (ds == DonationStatus.REQUESTED) pendingReq++;
            if (ds == DonationStatus.ACCEPTED) acceptedDon++;
            if (ds == DonationStatus.COMPLETED) {
                completedDon++;
                donatedQty += d.getDonationQuantity();
                BigDecimal unitPrice = d.getFoodItemId() != null ? foodPriceMap.getOrDefault(d.getFoodItemId(), BigDecimal.ZERO) : BigDecimal.ZERO;
                if (unitPrice.compareTo(BigDecimal.ZERO) > 0) {
                    donationVal = donationVal.add(unitPrice.multiply(BigDecimal.valueOf(d.getDonationQuantity())));
                }
            }
            if (ds == DonationStatus.CANCELLED) cancelledDon++;

            donStatusDist.put(ds.getDisplayName(), donStatusDist.getOrDefault(ds.getDisplayName(), 0) + 1);
            String ym = dDate.format(ymFmt);
            monthlyDon.put(ym, monthlyDon.getOrDefault(ym, 0) + d.getDonationQuantity());
        }

        data.setFilteredDonations(donations);
        data.setTotalDonations(donations.size());
        data.setActiveDonations(activeDon);
        data.setPendingRequests(pendingReq);
        data.setAcceptedDonations(acceptedDon);
        data.setCompletedDonations(completedDon);
        data.setCancelledDonations(cancelledDon);
        data.setDonatedQuantity(donatedQty);
        data.setTotalDonationValue(donationVal.setScale(2, RoundingMode.HALF_UP));
        data.setDonationStatusDistribution(donStatusDist);
        data.setMonthlyDonations(monthlyDon);

        // 3. Filter and aggregate WasteRecords
        List<WasteRecord> wasteList = new ArrayList<>();
        int wasteRecQty = 0;
        BigDecimal totalLoss = BigDecimal.ZERO;
        Map<String, Integer> wasteReasonMap = new LinkedHashMap<>();
        Map<String, Integer> wasteCatMap = new LinkedHashMap<>();
        Map<String, BigDecimal> monthlyLossMap = new TreeMap<>();

        for (WasteRecord w : rawWaste) {
            LocalDate wDate = w.getRecordedAt() != null ? w.getRecordedAt().toLocalDate() : LocalDate.now();
            if (wDate.isBefore(start) || wDate.isAfter(end)) {
                continue;
            }
            if (isFilterSet(f.getWasteReason()) && !f.getWasteReason().equalsIgnoreCase(w.getWasteReason().getDisplayName())) {
                continue;
            }
            wasteList.add(w);
            wasteRecQty += w.getWastedQuantity();
            BigDecimal loss = w.getEstimatedLoss() != null ? w.getEstimatedLoss() : BigDecimal.ZERO;
            totalLoss = totalLoss.add(loss);

            String rName = w.getWasteReason().getDisplayName();
            wasteReasonMap.put(rName, wasteReasonMap.getOrDefault(rName, 0) + w.getWastedQuantity());

            String cat = w.getFoodItemId() != null ? foodCategoryMap.getOrDefault(w.getFoodItemId(), "Other") : "Other";
            wasteCatMap.put(cat, wasteCatMap.getOrDefault(cat, 0) + w.getWastedQuantity());

            String ym = wDate.format(ymFmt);
            monthlyLossMap.put(ym, monthlyLossMap.getOrDefault(ym, BigDecimal.ZERO).add(loss));
        }

        data.setFilteredWaste(wasteList);
        data.setTotalWasteRecords(wasteList.size());
        data.setTotalWasteRecordQuantity(wasteRecQty);
        data.setTotalEstimatedLoss(totalLoss.setScale(2, RoundingMode.HALF_UP));
        data.setWasteByReason(wasteReasonMap);
        data.setWasteByCategory(wasteCatMap);
        data.setMonthlyWasteLoss(monthlyLossMap);

        return data;
    }

    private List<FoodItem> loadScopedFoods(String currentUsername, AnalyticsFilter filter) {
        if (UserSession.isFoodDonor()) {
            return foodManager.getOwnedFoodForDonor(currentUsername);
        }
        List<FoodItem> items = foodManager.getAllFood();
        if (UserSession.isAdmin() && isFilterSet(filter.getTargetUsername())) {
            String target = filter.getTargetUsername().trim();
            return items.stream().filter(i -> target.equalsIgnoreCase(i.getOwnerUsername())).toList();
        }
        return items;
    }

    private List<Donation> loadScopedDonations(AnalyticsFilter filter) {
        if (UserSession.isAdmin()) {
            List<Donation> all = donationManager.getAllDonations();
            if (isFilterSet(filter.getTargetUsername())) {
                String target = filter.getTargetUsername().trim();
                return all.stream().filter(d -> target.equalsIgnoreCase(d.getDonorUsername())
                        || target.equalsIgnoreCase(d.getRequestedBy())).toList();
            }
            return all;
        }
        if (UserSession.isFoodDonor()) {
            return donationManager.getMyDonations();
        }
        return donationManager.getMyRequests();
    }

    private List<WasteRecord> loadScopedWaste(AnalyticsFilter filter) {
        if (UserSession.isFoodDonor()) {
            return List.of();
        }
        if (UserSession.isAdmin()) {
            if (isFilterSet(filter.getTargetUsername())) {
                return wasteManager.getWasteRecordsByUser(filter.getTargetUsername().trim());
            }
            return wasteManager.getAllWasteRecords();
        }
        return wasteManager.getMyWasteRecords();
    }

    private boolean isFilterSet(String value) {
        return value != null && !value.isBlank() && !"All".equalsIgnoreCase(value.trim());
    }

    public void closeConnection() {
        foodManager.closeConnection();
        donationManager.closeConnection();
        wasteManager.closeConnection();
    }
}
