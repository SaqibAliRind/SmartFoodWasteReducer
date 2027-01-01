package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.AnalyticsManager;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.AnalyticsData;
import com.smartfoodwaste.model.AnalyticsFilter;
import com.smartfoodwaste.model.DateRangePreset;
import com.smartfoodwaste.model.FoodConstants;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.report.PDFReportGenerator;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.CsvExporter;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class FoodAnalyticsController {

    @FXML private ComboBox<DateRangePreset> datePresetCombo;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private ComboBox<String> statusCombo;
    @FXML private ComboBox<String> userFilterCombo;

    @FXML private Label totalQtyLabel;
    @FXML private Label availableQtyLabel;
    @FXML private Label usedQtyLabel;
    @FXML private Label wastedQtyLabel;
    @FXML private Label inventoryValueLabel;
    @FXML private Label estimatedLossLabel;
    @FXML private Label completedDonationsLabel;
    @FXML private Label completionRateLabel;

    @FXML private PieChart distributionPieChart;
    @FXML private BarChart<String, Number> usedVsWastedChart;
    @FXML private BarChart<String, Number> categoryBarChart;
    @FXML private BarChart<String, Number> expiryBarChart;
    @FXML private BarChart<String, Number> donationBarChart;
    @FXML private PieChart wasteReasonPieChart;
    @FXML private LineChart<String, Number> monthlyLossLineChart;

    @FXML private Label utilizationLabel;
    @FXML private ProgressBar utilizationProgress;

    private AnalyticsData latestData;
    private AnalyticsFilter latestFilter = new AnalyticsFilter();

    @FXML
    public void initialize() {
        datePresetCombo.setItems(FXCollections.observableArrayList(DateRangePreset.values()));
        datePresetCombo.setValue(DateRangePreset.ALL_TIME);
        datePresetCombo.valueProperty().addListener((o, ov, nv) -> {
            boolean custom = nv == DateRangePreset.CUSTOM;
            startDatePicker.setDisable(!custom);
            endDatePicker.setDisable(!custom);
            if (!custom && nv != null) {
                startDatePicker.setValue(nv.resolveStartDate(null));
                endDatePicker.setValue(nv.resolveEndDate(null));
            }
        });
        startDatePicker.setDisable(true);
        endDatePicker.setDisable(true);
        startDatePicker.setValue(DateRangePreset.ALL_TIME.resolveStartDate(null));
        endDatePicker.setValue(DateRangePreset.ALL_TIME.resolveEndDate(null));

        categoryCombo.getItems().add("All");
        categoryCombo.getItems().addAll(FoodConstants.CATEGORIES);
        categoryCombo.setValue("All");

        statusCombo.setItems(FXCollections.observableArrayList("All", "Available", "Used", "Wasted", "Donated"));
        statusCombo.setValue("All");

        boolean isAdmin = UserSession.isAdmin();
        userFilterCombo.setVisible(isAdmin);
        userFilterCombo.setManaged(isAdmin);
        if (isAdmin) {
            loadAdminUsers();
        }

        loadAnalytics();
    }

    private void loadAdminUsers() {
        UserManager um = new UserManager();
        try {
            userFilterCombo.getItems().add("All");
            for (User u : um.getAllUsers()) {
                userFilterCombo.getItems().add(u.getUsername());
            }
            userFilterCombo.setValue("All");
        } catch (Exception ignored) {
        } finally {
            um.closeConnection();
        }
    }

    @FXML
    public void loadAnalytics() {
        AnalyticsFilter filter = new AnalyticsFilter();
        try {
            filter.applyPreset(datePresetCombo.getValue(), startDatePicker.getValue(), endDatePicker.getValue());
        } catch (IllegalArgumentException ex) {
            AlertHelper.showWarning("Invalid Date Range", ex.getMessage());
            return;
        }
        filter.setFoodCategory(categoryCombo.getValue());
        filter.setFoodStatus(statusCombo.getValue());
        if (UserSession.isAdmin()) {
            filter.setTargetUsername(userFilterCombo.getValue());
        }
        this.latestFilter = filter;

        Task<AnalyticsData> task = new Task<>() {
            @Override
            protected AnalyticsData call() {
                AnalyticsManager am = new AnalyticsManager();
                try {
                    return am.loadAnalytics(filter);
                } finally {
                    am.closeConnection();
                }
            }
        };

        task.setOnSucceeded(e -> {
            latestData = task.getValue();
            renderAnalytics(latestData);
        });
        task.setOnFailed(e -> {
            Throwable err = task.getException();
            AlertHelper.showError("Analytics Error", err != null ? err.getMessage() : "Unable to load analytics.");
        });

        Thread t = new Thread(task, "analytics-loader");
        t.setDaemon(true);
        t.start();
    }

    private void renderAnalytics(AnalyticsData data) {
        totalQtyLabel.setText(String.valueOf(data.getTotalFoodQuantity()));
        availableQtyLabel.setText(String.valueOf(data.getAvailableQuantity()));
        usedQtyLabel.setText(String.valueOf(data.getUsedQuantity()));
        wastedQtyLabel.setText(String.valueOf(data.getWastedQuantity()));
        inventoryValueLabel.setText("$" + data.getTotalInventoryValue().toPlainString());
        estimatedLossLabel.setText("$" + data.getTotalEstimatedLoss().toPlainString());
        completedDonationsLabel.setText(String.valueOf(data.getCompletedDonations()));
        completionRateLabel.setText(data.getDonationCompletionRate() + "%");

        utilizationLabel.setText("Food Utilization: " + data.getUtilizationPercentage() + "%");
        AnimationHelper.animateProgress(utilizationProgress, data.getUtilizationPercentage() / 100.0);

        // 1. Distribution Pie
        distributionPieChart.setData(FXCollections.observableArrayList(
                new PieChart.Data("Available (" + data.getAvailableQuantity() + ")", data.getAvailableQuantity()),
                new PieChart.Data("Used (" + data.getUsedQuantity() + ")", data.getUsedQuantity()),
                new PieChart.Data("Wasted (" + data.getWastedQuantity() + ")", data.getWastedQuantity())
        ));

        // 2. Used vs Wasted Bar
        usedVsWastedChart.getData().clear();
        XYChart.Series<String, Number> uwSeries = new XYChart.Series<>();
        uwSeries.getData().add(new XYChart.Data<>("Used", data.getUsedQuantity()));
        uwSeries.getData().add(new XYChart.Data<>("Wasted", data.getWastedQuantity()));
        usedVsWastedChart.getData().add(uwSeries);

        // 3. Category Bar
        categoryBarChart.getData().clear();
        XYChart.Series<String, Number> catSeries = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : data.getQuantityByCategory().entrySet()) {
            catSeries.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        categoryBarChart.getData().add(catSeries);

        // 4. Expiry Bar
        expiryBarChart.getData().clear();
        XYChart.Series<String, Number> expSeries = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : data.getExpiryDistribution().entrySet()) {
            expSeries.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        expiryBarChart.getData().add(expSeries);

        // 5. Donation Status Bar
        donationBarChart.getData().clear();
        XYChart.Series<String, Number> donSeries = new XYChart.Series<>();
        for (Map.Entry<String, Integer> entry : data.getDonationStatusDistribution().entrySet()) {
            donSeries.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        donationBarChart.getData().add(donSeries);

        // 6. Waste by Reason Pie
        wasteReasonPieChart.getData().clear();
        for (Map.Entry<String, Integer> entry : data.getWasteByReason().entrySet()) {
            wasteReasonPieChart.getData().add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
        }

        // 7. Monthly Financial Loss LineChart
        monthlyLossLineChart.getData().clear();
        XYChart.Series<String, Number> lossSeries = new XYChart.Series<>();
        for (Map.Entry<String, BigDecimal> entry : data.getMonthlyWasteLoss().entrySet()) {
            lossSeries.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        monthlyLossLineChart.getData().add(lossSeries);
    }

    @FXML
    private void handleExportPdf() {
        if (latestData == null) {
            AlertHelper.showWarning("No Data", "Please wait for analytics data to load first.");
            return;
        }
        PDFReportGenerator.ReportType type = UserSession.isAdmin()
                ? PDFReportGenerator.ReportType.COMPLETE_ADMIN
                : (UserSession.isFoodDonor() ? PDFReportGenerator.ReportType.DONATION : PDFReportGenerator.ReportType.FOOD_INVENTORY);

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Analytics PDF Report");
        chooser.setInitialFileName(type.getSuggestedFileName());
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files (*.pdf)", "*.pdf"));
        File file = chooser.showSaveDialog(totalQtyLabel.getScene().getWindow());
        if (file == null) return;

        try {
            new PDFReportGenerator().writePdfFromData(type, latestData, latestFilter, file);
            AlertHelper.showInfo("PDF Exported", "Report saved to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            AlertHelper.showError("PDF Error", ex.getMessage());
        }
    }

    @FXML
    private void handleExportCsv() {
        if (latestData == null) {
            AlertHelper.showWarning("No Data", "Please wait for analytics data to load first.");
            return;
        }
        CsvExporter.export(
                totalQtyLabel.getScene().getWindow(),
                "Analytics_Summary_" + java.time.LocalDate.now() + ".csv",
                List.of("Metric", "Value"),
                CsvExporter.buildAnalyticsSummaryRows(latestData)
        );
    }
}
