package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.AnalyticsManager;
import com.smartfoodwaste.model.AnalyticsData;
import com.smartfoodwaste.model.AnalyticsFilter;
import com.smartfoodwaste.model.DateRangePreset;
import com.smartfoodwaste.report.PDFReportGenerator;
import com.smartfoodwaste.report.PDFReportGenerator.ReportType;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.CsvExporter;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.util.List;

public class ReportsController {

    @FXML private ComboBox<ReportType> reportTypeCombo;
    @FXML private ComboBox<DateRangePreset> datePresetCombo;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextArea previewArea;

    @FXML
    public void initialize() {
        if (UserSession.isAdmin()) {
            reportTypeCombo.setItems(FXCollections.observableArrayList(ReportType.values()));
            reportTypeCombo.setValue(ReportType.COMPLETE_ADMIN);
        } else if (UserSession.isFoodDonor()) {
            reportTypeCombo.setItems(FXCollections.observableArrayList(
                    ReportType.DONATION, ReportType.FOOD_INVENTORY, ReportType.EXPIRY
            ));
            reportTypeCombo.setValue(ReportType.DONATION);
        } else {
            reportTypeCombo.setItems(FXCollections.observableArrayList(
                    ReportType.FOOD_INVENTORY, ReportType.EXPIRY, ReportType.DONATION,
                    ReportType.WASTE, ReportType.FINANCIAL_LOSS
            ));
            reportTypeCombo.setValue(ReportType.FOOD_INVENTORY);
        }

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

        handlePreview();
    }

    private AnalyticsFilter buildFilter() {
        AnalyticsFilter filter = new AnalyticsFilter();
        filter.applyPreset(datePresetCombo.getValue(), startDatePicker.getValue(), endDatePicker.getValue());
        return filter;
    }

    @FXML
    private void handlePreview() {
        try {
            AnalyticsFilter filter = buildFilter();
            AnalyticsManager am = new AnalyticsManager();
            AnalyticsData data;
            try {
                data = am.loadAnalytics(filter);
            } finally {
                am.closeConnection();
            }

            ReportType type = reportTypeCombo.getValue();
            StringBuilder sb = new StringBuilder();
            sb.append("Report Type: ").append(type.getTitle()).append("\n");
            sb.append("Date Range: ").append(filter.getStartDate()).append(" to ").append(filter.getEndDate()).append("\n");
            sb.append("------------------------------------------------------------\n");
            sb.append("Food Records: ").append(data.getTotalFoodItems())
                    .append(" (Total Qty: ").append(data.getTotalFoodQuantity()).append(")\n");
            sb.append("Expiry Breakdown — Fresh: ").append(data.getFreshCount())
                    .append(", Expiring Soon: ").append(data.getExpiringSoonCount())
                    .append(", Urgent: ").append(data.getUrgentCount())
                    .append(", Expired: ").append(data.getExpiredCount()).append("\n");
            sb.append("Donations: ").append(data.getTotalDonations())
                    .append(" (Completed: ").append(data.getCompletedDonations())
                    .append(", Completion Rate: ").append(data.getDonationCompletionRate()).append("%)\n");
            if (!UserSession.isFoodDonor()) {
                sb.append("Waste Records: ").append(data.getTotalWasteRecords())
                        .append(" (Total Wasted Qty: ").append(data.getTotalWasteRecordQuantity())
                        .append(", Est. Financial Loss: $").append(data.getTotalEstimatedLoss().toPlainString()).append(")\n");
            }
            sb.append("Inventory Value: $").append(data.getTotalInventoryValue().toPlainString()).append("\n");
            previewArea.setText(sb.toString());
        } catch (Exception ex) {
            AlertHelper.showError("Preview Error", ex.getMessage());
        }
    }

    @FXML
    private void handleGeneratePdf() {
        ReportType type = reportTypeCombo.getValue();
        try {
            AnalyticsFilter filter = buildFilter();
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save PDF Report");
            chooser.setInitialFileName(type.getSuggestedFileName());
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files (*.pdf)", "*.pdf"));
            File file = chooser.showSaveDialog(previewArea.getScene().getWindow());
            if (file == null) return;

            new PDFReportGenerator().generateReport(type, filter, file);
            AlertHelper.showInfo("PDF Generated", "Report saved successfully to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            AlertHelper.showError("PDF Error", ex.getMessage());
        }
    }

    @FXML
    private void handleExportCsv() {
        ReportType type = reportTypeCombo.getValue();
        try {
            AnalyticsFilter filter = buildFilter();
            AnalyticsManager am = new AnalyticsManager();
            AnalyticsData data;
            try {
                data = am.loadAnalytics(filter);
            } finally {
                am.closeConnection();
            }

            switch (type) {
                case FOOD_INVENTORY -> CsvExporter.export(
                        previewArea.getScene().getWindow(),
                        "Food_Inventory_" + LocalDate.now() + ".csv",
                        List.of("Food ID", "Name", "Category", "Quantity", "Unit", "Purchase Date", "Expiry Date", "Location", "Condition", "Price", "Status", "Owner"),
                        CsvExporter.buildFoodRows(data.getFilteredFoods())
                );
                case EXPIRY -> CsvExporter.export(
                        previewArea.getScene().getWindow(),
                        "Expiry_Tracking_" + LocalDate.now() + ".csv",
                        List.of("Food ID", "Name", "Quantity", "Unit", "Expiry Date", "Days Remaining", "Expiry Tier"),
                        CsvExporter.buildExpiryRows(data.getFilteredFoods())
                );
                case DONATION -> CsvExporter.export(
                        previewArea.getScene().getWindow(),
                        "Donation_History_" + LocalDate.now() + ".csv",
                        List.of("Donation ID", "Food Name", "Donor", "Requested By", "Quantity", "Unit", "Pickup Location", "Status", "Date"),
                        CsvExporter.buildDonationRows(data.getFilteredDonations())
                );
                case WASTE -> CsvExporter.export(
                        previewArea.getScene().getWindow(),
                        "Waste_Records_" + LocalDate.now() + ".csv",
                        List.of("Waste ID", "Food Name", "Wasted Qty", "Unit", "Reason", "Unit Price", "Est. Loss", "Owner", "Recorded At", "Notes"),
                        CsvExporter.buildWasteRows(data.getFilteredWaste())
                );
                case FINANCIAL_LOSS, COMPLETE_ADMIN -> CsvExporter.export(
                        previewArea.getScene().getWindow(),
                        "Analytics_Summary_" + LocalDate.now() + ".csv",
                        List.of("Metric", "Value"),
                        CsvExporter.buildAnalyticsSummaryRows(data)
                );
            }
        } catch (Exception ex) {
            AlertHelper.showError("CSV Export Error", ex.getMessage());
        }
    }
}
