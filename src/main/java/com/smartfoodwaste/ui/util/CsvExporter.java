package com.smartfoodwaste.ui.util;

import com.smartfoodwaste.model.AnalyticsData;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.WasteRecord;
import com.smartfoodwaste.service.ExpiryChecker;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility for exporting tabular data to RFC-4180 compliant UTF-8 CSV files.
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static void export(Window owner, String defaultFileName, List<String> headers, List<List<String>> rows) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export to CSV");
        chooser.setInitialFileName(defaultFileName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));

        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return;
        }

        try {
            writeCsv(file, headers, rows);
            AlertHelper.showInfo("Export Successful", "Data exported to:\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            AlertHelper.showError("Export Error", "Failed to write CSV file: " + ex.getMessage());
        }
    }

    /**
     * Writes UTF-8 RFC-4180 CSV content directly to a target file (headlessly testable).
     */
    public static void writeCsv(File file, List<String> headers, List<List<String>> rows) throws IOException {
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write(toCsvLine(headers));
            writer.newLine();
            if (rows != null) {
                for (List<String> row : rows) {
                    writer.write(toCsvLine(row));
                    writer.newLine();
                }
            }
        }
    }

    public static List<List<String>> buildFoodRows(List<FoodItem> foods) {
        List<List<String>> rows = new ArrayList<>();
        for (FoodItem f : foods) {
            rows.add(List.of(
                    safe(f.getId()), safe(f.getName()), safe(f.getCategory()),
                    String.valueOf(f.getQuantity()), safe(f.getUnit()),
                    f.getPurchaseDate() != null ? f.getPurchaseDate().toString() : "",
                    safe(f.getExpiryDate()), safe(f.getStorageLocation()),
                    f.getFoodCondition() != null ? f.getFoodCondition().getDisplayName() : "Good",
                    f.getPurchasePrice() != null ? f.getPurchasePrice().toPlainString() : "0.00",
                    safe(f.getStatus()), safe(f.getOwnerUsername())
            ));
        }
        return rows;
    }

    public static List<List<String>> buildExpiryRows(List<FoodItem> foods) {
        List<List<String>> rows = new ArrayList<>();
        for (FoodItem f : foods) {
            rows.add(List.of(
                    safe(f.getId()), safe(f.getName()), String.valueOf(f.getQuantity()),
                    safe(f.getUnit()), safe(f.getExpiryDate()),
                    String.valueOf(ExpiryChecker.getDaysRemaining(f)),
                    ExpiryChecker.getExpiryStatus(f).getDisplayName()
            ));
        }
        return rows;
    }

    public static List<List<String>> buildDonationRows(List<Donation> donations) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<List<String>> rows = new ArrayList<>();
        for (Donation d : donations) {
            rows.add(List.of(
                    safe(d.getDonationId()), safe(d.getFoodName()), safe(d.getDonorName()),
                    safe(d.getRequestedBy()), String.valueOf(d.getDonationQuantity()),
                    safe(d.getUnit()), safe(d.getPickupLocation()), safe(d.getStatus()),
                    d.getCreatedAt() != null ? d.getCreatedAt().format(fmt) : safe(d.getDonationDate())
            ));
        }
        return rows;
    }

    public static List<List<String>> buildWasteRows(List<WasteRecord> waste) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        List<List<String>> rows = new ArrayList<>();
        for (WasteRecord w : waste) {
            rows.add(List.of(
                    safe(w.getWasteId()), safe(w.getFoodName()), String.valueOf(w.getWastedQuantity()),
                    safe(w.getUnit()), w.getWasteReason().getDisplayName(),
                    w.getPurchasePrice() != null ? w.getPurchasePrice().toPlainString() : "0.00",
                    w.getEstimatedLoss() != null ? w.getEstimatedLoss().toPlainString() : "0.00",
                    safe(w.getOwnerUsername()),
                    w.getRecordedAt() != null ? w.getRecordedAt().format(fmt) : "",
                    safe(w.getNotes())
            ));
        }
        return rows;
    }

    public static List<List<String>> buildAnalyticsSummaryRows(AnalyticsData data) {
        return List.of(
                List.of("Total Food Items", String.valueOf(data.getTotalFoodItems())),
                List.of("Total Food Quantity", String.valueOf(data.getTotalFoodQuantity())),
                List.of("Available Quantity", String.valueOf(data.getAvailableQuantity())),
                List.of("Used Quantity", String.valueOf(data.getUsedQuantity())),
                List.of("Wasted Quantity", String.valueOf(data.getWastedQuantity())),
                List.of("Utilization %", String.valueOf(data.getUtilizationPercentage())),
                List.of("Total Donations", String.valueOf(data.getTotalDonations())),
                List.of("Completed Donations", String.valueOf(data.getCompletedDonations())),
                List.of("Donation Completion Rate %", String.valueOf(data.getDonationCompletionRate())),
                List.of("Total Waste Records", String.valueOf(data.getTotalWasteRecords())),
                List.of("Total Estimated Financial Loss", "$" + data.getTotalEstimatedLoss().toPlainString()),
                List.of("Total Inventory Value", "$" + data.getTotalInventoryValue().toPlainString())
        );
    }

    public static String toCsvLine(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(values.get(i)));
        }
        return sb.toString();
    }

    public static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }

    private static String safe(String val) {
        return val != null ? val : "";
    }
}
