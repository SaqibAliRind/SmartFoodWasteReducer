package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class FoodAnalyticsController {

    @FXML private Label totalQtyLabel;
    @FXML private Label availableQtyLabel;
    @FXML private Label usedQtyLabel;
    @FXML private Label wastedQtyLabel;

    @FXML private PieChart distributionPieChart;
    @FXML private BarChart<String, Number> usedVsWastedChart;
    @FXML private BarChart<String, Number> categoryBarChart;

    @FXML private Label utilizationLabel;
    @FXML private ProgressBar utilizationProgress;

    @FXML
    public void initialize() {
        loadAnalytics();
    }

    @FXML
    public void loadAnalytics() {
        FoodManager manager = null;
        try {
            manager = new FoodManager();
            List<FoodItem> foodList = manager.getAllFood();
            renderAnalytics(foodList);
        } catch (Exception ex) {
            AlertHelper.showError("Analytics Error", "Unable to load analytics data: " + ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private void renderAnalytics(List<FoodItem> foodList) {
        int availableQty = 0;
        int usedQty = 0;
        int wastedQty = 0;
        int totalQty = 0;

        Map<String, Integer> categoryData = new TreeMap<>();

        for (FoodItem food : foodList) {
            int qty = food.getQuantity();
            totalQty += qty;

            String status = food.getStatus() != null ? food.getStatus() : "";
            if ("Available".equalsIgnoreCase(status)) {
                availableQty += qty;
            } else if ("Used".equalsIgnoreCase(status)) {
                usedQty += qty;
            } else if ("Wasted".equalsIgnoreCase(status)) {
                wastedQty += qty;
            }

            String category = food.getCategory();
            if (category == null || category.trim().isEmpty()) {
                category = "Uncategorized";
            }
            categoryData.put(category, categoryData.getOrDefault(category, 0) + qty);
        }

        int utilizationPct = totalQty > 0 ? (int) Math.round((usedQty * 100.0) / totalQty) : 0;

        totalQtyLabel.setText(String.valueOf(totalQty));
        availableQtyLabel.setText(String.valueOf(availableQty));
        usedQtyLabel.setText(String.valueOf(usedQty));
        wastedQtyLabel.setText(String.valueOf(wastedQty));

        utilizationLabel.setText("Food Utilization: " + utilizationPct + "%");
        AnimationHelper.animateProgress(utilizationProgress, totalQty > 0 ? (usedQty * 1.0) / totalQty : 0.0);

        // 1. Pie Chart
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList(
                new PieChart.Data("Available (" + availableQty + ")", availableQty),
                new PieChart.Data("Used (" + usedQty + ")", usedQty),
                new PieChart.Data("Wasted (" + wastedQty + ")", wastedQty)
        );
        distributionPieChart.setData(pieData);

        // 2. Used vs Wasted Bar Chart
        usedVsWastedChart.getData().clear();
        XYChart.Series<String, Number> comparisonSeries = new XYChart.Series<>();
        comparisonSeries.setName("Quantity");
        comparisonSeries.getData().add(new XYChart.Data<>("Used", usedQty));
        comparisonSeries.getData().add(new XYChart.Data<>("Wasted", wastedQty));
        usedVsWastedChart.getData().add(comparisonSeries);

        // 3. Category Analysis Bar Chart
        categoryBarChart.getData().clear();
        XYChart.Series<String, Number> categorySeries = new XYChart.Series<>();
        categorySeries.setName("Quantity");
        if (categoryData.isEmpty()) {
            categorySeries.getData().add(new XYChart.Data<>("No Data", 0));
        } else {
            for (Map.Entry<String, Integer> entry : categoryData.entrySet()) {
                categorySeries.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
            }
        }
        categoryBarChart.getData().add(categorySeries);
    }
}
