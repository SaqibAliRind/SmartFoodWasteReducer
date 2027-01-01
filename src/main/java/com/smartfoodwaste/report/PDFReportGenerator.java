package com.smartfoodwaste.report;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.ColumnText;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfPageEventHelper;
import com.itextpdf.text.pdf.PdfWriter;
import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.AnalyticsManager;
import com.smartfoodwaste.model.AnalyticsData;
import com.smartfoodwaste.model.AnalyticsFilter;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.ExpiryStatus;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.WasteRecord;
import com.smartfoodwaste.service.ExpiryChecker;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Generates green-themed iText PDF reports for inventory, expiry, donations, waste, financial loss, and admin overview.
 */
public class PDFReportGenerator {

    public enum ReportType {
        FOOD_INVENTORY("Food Inventory Report", "Food_Inventory_Report"),
        EXPIRY("Expiry Tracking Report", "Expiry_Report"),
        DONATION("Food Donation Report", "Donation_Report"),
        WASTE("Food Waste Report", "Waste_Report"),
        FINANCIAL_LOSS("Financial Loss Report", "Financial_Loss_Report"),
        COMPLETE_ADMIN("Complete Admin System Report", "Complete_Admin_Report");

        private final String title;
        private final String filePrefix;

        ReportType(String title, String filePrefix) {
            this.title = title;
            this.filePrefix = filePrefix;
        }

        public String getTitle() { return title; }
        public String getSuggestedFileName() { return filePrefix + "_" + LocalDate.now() + ".pdf"; }

        @Override
        public String toString() { return title; }
    }

    private static final BaseColor DARK_GREEN = new BaseColor(20, 83, 45);
    private static final BaseColor PRIMARY_GREEN = new BaseColor(22, 163, 74);
    private static final BaseColor LIGHT_ROW = new BaseColor(240, 253, 244);

    static class ReportFooter extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            Font footerFont = new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL, BaseColor.GRAY);
            Phrase footer = new Phrase(
                    "Smart Food Waste Reducer  |  Generated " + LocalDate.now() + "  |  Page " + writer.getPageNumber(),
                    footerFont
            );
            ColumnText.showTextAligned(
                    canvas,
                    Element.ALIGN_CENTER,
                    footer,
                    (document.right() + document.left()) / 2,
                    document.bottom() - 18,
                    0
            );
        }
    }

    /**
     * Legacy Admin-only entry point preserved for backward compatibility.
     */
    public void generatePDFReport() {
        if (!UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admin can generate PDF reports.");
        }
        generateReport(ReportType.COMPLETE_ADMIN, new AnalyticsFilter(), new File("FoodWasteReport.pdf"));
    }

    /**
     * Generates a role-authorized PDF report into the selected target file.
     */
    public File generateReport(ReportType type, AnalyticsFilter filter, File targetFile) {
        if (!UserSession.isLoggedIn()) {
            throw new SecurityException("Please sign in first.");
        }
        if (type == ReportType.COMPLETE_ADMIN && !UserSession.isAdmin()) {
            throw new SecurityException("Access Denied! Only Admin can generate the Complete Admin Report.");
        }
        if ((type == ReportType.WASTE || type == ReportType.FINANCIAL_LOSS) && UserSession.isFoodDonor()) {
            throw new SecurityException("Access Denied! Food Donors cannot generate waste/financial loss reports.");
        }
        if (targetFile == null) {
            throw new IllegalArgumentException("Target PDF file cannot be null.");
        }

        AnalyticsManager am = new AnalyticsManager();
        try {
            AnalyticsData data = am.loadAnalytics(filter);
            return writePdfFromData(type, data, filter, targetFile);
        } finally {
            am.closeConnection();
        }
    }

    /**
     * Writes a PDF report directly from an already-computed AnalyticsData snapshot.
     */
    public File writePdfFromData(ReportType type, AnalyticsData data, AnalyticsFilter filter, File targetFile) {
        Document document = new Document();
        try {
            if (targetFile.getParentFile() != null && !targetFile.getParentFile().exists()) {
                targetFile.getParentFile().mkdirs();
            }
            PdfWriter writer = PdfWriter.getInstance(document, new FileOutputStream(targetFile));
            writer.setPageEvent(new ReportFooter());
            document.open();

            addHeader(document, type, filter);

            switch (type) {
                case FOOD_INVENTORY -> addFoodInventorySection(document, data);
                case EXPIRY -> addExpirySection(document, data);
                case DONATION -> addDonationSection(document, data);
                case WASTE -> addWasteSection(document, data);
                case FINANCIAL_LOSS -> addFinancialLossSection(document, data);
                case COMPLETE_ADMIN -> {
                    addSummaryBlock(document, data);
                    addFoodInventorySection(document, data);
                    addExpirySection(document, data);
                    addDonationSection(document, data);
                    addWasteSection(document, data);
                    addFinancialLossSection(document, data);
                }
            }

            document.close();
            return targetFile;
        } catch (DocumentException | IOException ex) {
            throw new RuntimeException("PDF Generation Error: " + ex.getMessage(), ex);
        }
    }

    private void addHeader(Document doc, ReportType type, AnalyticsFilter filter) throws DocumentException {
        Font brandFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, DARK_GREEN);
        Font subFont = new Font(Font.FontFamily.HELVETICA, 13, Font.BOLD, PRIMARY_GREEN);
        Font metaFont = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, BaseColor.DARK_GRAY);

        Paragraph brand = new Paragraph("SMART FOOD WASTE REDUCER", brandFont);
        brand.setAlignment(Element.ALIGN_CENTER);
        doc.add(brand);

        Paragraph title = new Paragraph(type.getTitle(), subFont);
        title.setAlignment(Element.ALIGN_CENTER);
        doc.add(title);

        User u = UserSession.getCurrentUser();
        String userLine = u != null ? (u.getFullName() + " (" + u.getUsername() + " - " + u.getRoleEnum().getDisplayName() + ")") : "System";
        doc.add(new Paragraph("Generated Date: " + LocalDate.now() + "   |   Generated By: " + userLine, metaFont));
        if (filter != null && filter.getStartDate() != null && filter.getEndDate() != null) {
            doc.add(new Paragraph("Date Range: " + filter.getStartDate() + " to " + filter.getEndDate(), metaFont));
        }
        doc.add(new Paragraph(" "));
    }

    private void addSummaryBlock(Document doc, AnalyticsData data) throws DocumentException {
        addSectionTitle(doc, "EXECUTIVE SUMMARY");
        doc.add(new Paragraph("Total Registered Users: " + data.getTotalRegisteredUsers()));
        doc.add(new Paragraph("Total Food Records: " + data.getTotalFoodItems() + " (Total Quantity: " + data.getTotalFoodQuantity() + ")"));
        doc.add(new Paragraph("Available Qty: " + data.getAvailableQuantity() + " | Used Qty: " + data.getUsedQuantity()
                + " | Wasted Qty: " + data.getWastedQuantity() + " | Utilization: " + data.getUtilizationPercentage() + "%"));
        doc.add(new Paragraph("Total Donations: " + data.getTotalDonations() + " (Completed: " + data.getCompletedDonations()
                + ", Active: " + data.getActiveDonations() + ", Completion Rate: " + data.getDonationCompletionRate() + "%)"));
        doc.add(new Paragraph("Total Waste Records: " + data.getTotalWasteRecords()
                + " | Total Estimated Loss: $" + data.getTotalEstimatedLoss().toPlainString()));
        doc.add(new Paragraph("Total Inventory Value: $" + data.getTotalInventoryValue().toPlainString()));
        doc.add(new Paragraph(" "));
    }

    private void addFoodInventorySection(Document doc, AnalyticsData data) throws DocumentException {
        addSectionTitle(doc, "FOOD INVENTORY DETAILS (" + data.getFilteredFoods().size() + " records)");
        List<FoodItem> list = data.getFilteredFoods();
        if (list.isEmpty()) {
            doc.add(new Paragraph("No food inventory records match the selected criteria."));
            doc.add(new Paragraph(" "));
            return;
        }
        PdfPTable table = createStyledTable(new String[]{
                "Food ID", "Name", "Category", "Qty", "Expiry Date", "Condition", "Location", "Status"
        });
        boolean alt = false;
        for (FoodItem f : list) {
            addStyledRow(table, new String[]{
                    safe(f.getId()), safe(f.getName()), safe(f.getCategory()),
                    f.getQuantity() + " " + safe(f.getUnit()), safe(f.getExpiryDate()),
                    f.getFoodCondition() != null ? f.getFoodCondition().getDisplayName() : "Good",
                    safe(f.getStorageLocation()), safe(f.getStatus())
            }, alt);
            alt = !alt;
        }
        doc.add(table);
        doc.add(new Paragraph(" "));
    }

    private void addExpirySection(Document doc, AnalyticsData data) throws DocumentException {
        addSectionTitle(doc, "EXPIRY TRACKING SUMMARY");
        doc.add(new Paragraph("Fresh (>7d): " + data.getFreshCount()
                + " | Expiring Soon (3-7d): " + data.getExpiringSoonCount()
                + " | Urgent (0-2d): " + data.getUrgentCount()
                + " | Expired: " + data.getExpiredCount()));
        doc.add(new Paragraph(" "));

        List<FoodItem> list = data.getFilteredFoods();
        if (list.isEmpty()) {
            doc.add(new Paragraph("No food items to evaluate for expiry."));
            doc.add(new Paragraph(" "));
            return;
        }
        PdfPTable table = createStyledTable(new String[]{
                "Food ID", "Name", "Qty", "Expiry Date", "Days Left", "Expiry Tier"
        });
        boolean alt = false;
        for (FoodItem f : list) {
            ExpiryStatus es = ExpiryChecker.getExpiryStatus(f);
            long days = ExpiryChecker.getDaysRemaining(f);
            addStyledRow(table, new String[]{
                    safe(f.getId()), safe(f.getName()), f.getQuantity() + " " + safe(f.getUnit()),
                    safe(f.getExpiryDate()), String.valueOf(days), es.getDisplayName()
            }, alt);
            alt = !alt;
        }
        doc.add(table);
        doc.add(new Paragraph(" "));
    }

    private void addDonationSection(Document doc, AnalyticsData data) throws DocumentException {
        addSectionTitle(doc, "FOOD DONATION SUMMARY (" + data.getFilteredDonations().size() + " records)");
        List<Donation> list = data.getFilteredDonations();
        if (list.isEmpty()) {
            doc.add(new Paragraph("No donation records match the selected criteria."));
            doc.add(new Paragraph(" "));
            return;
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        PdfPTable table = createStyledTable(new String[]{
                "Donation ID", "Food", "Donor", "Recipient", "Qty", "Pickup", "Status", "Created"
        });
        boolean alt = false;
        for (Donation d : list) {
            addStyledRow(table, new String[]{
                    safe(d.getDonationId()), safe(d.getFoodName()), safe(d.getDonorName()),
                    safe(d.getRequestedBy()), d.getDonationQuantity() + " " + safe(d.getUnit()),
                    safe(d.getPickupLocation()), safe(d.getStatus()),
                    d.getCreatedAt() != null ? d.getCreatedAt().format(fmt) : safe(d.getDonationDate())
            }, alt);
            alt = !alt;
        }
        doc.add(table);
        doc.add(new Paragraph(" "));
    }

    private void addWasteSection(Document doc, AnalyticsData data) throws DocumentException {
        addSectionTitle(doc, "FOOD WASTE RECORDS (" + data.getFilteredWaste().size() + " records)");
        List<WasteRecord> list = data.getFilteredWaste();
        if (list.isEmpty()) {
            doc.add(new Paragraph("No waste records match the selected criteria."));
            doc.add(new Paragraph(" "));
            return;
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        PdfPTable table = createStyledTable(new String[]{
                "Waste ID", "Food", "Qty", "Reason", "Unit Price", "Est. Loss", "Recorded At"
        });
        boolean alt = false;
        for (WasteRecord w : list) {
            addStyledRow(table, new String[]{
                    safe(w.getWasteId()), safe(w.getFoodName()), w.getWastedQuantity() + " " + safe(w.getUnit()),
                    w.getWasteReason().getDisplayName(),
                    "$" + (w.getPurchasePrice() != null ? w.getPurchasePrice().toPlainString() : "0.00"),
                    "$" + (w.getEstimatedLoss() != null ? w.getEstimatedLoss().toPlainString() : "0.00"),
                    w.getRecordedAt() != null ? w.getRecordedAt().format(fmt) : ""
            }, alt);
            alt = !alt;
        }
        doc.add(table);
        doc.add(new Paragraph(" "));
    }

    private void addFinancialLossSection(Document doc, AnalyticsData data) throws DocumentException {
        addSectionTitle(doc, "FINANCIAL LOSS OVERVIEW");
        doc.add(new Paragraph("Total Wasted Quantity: " + data.getTotalWasteRecordQuantity()));
        doc.add(new Paragraph("Total Estimated Financial Loss: $" + data.getTotalEstimatedLoss().toPlainString()));
        doc.add(new Paragraph("Total Inventory Value: $" + data.getTotalInventoryValue().toPlainString()));
        doc.add(new Paragraph(" "));

        if (!data.getMonthlyWasteLoss().isEmpty()) {
            PdfPTable table = createStyledTable(new String[]{"Month", "Estimated Financial Loss"});
            boolean alt = false;
            for (Map.Entry<String, BigDecimal> entry : data.getMonthlyWasteLoss().entrySet()) {
                addStyledRow(table, new String[]{entry.getKey(), "$" + entry.getValue().toPlainString()}, alt);
                alt = !alt;
            }
            doc.add(table);
            doc.add(new Paragraph(" "));
        }
    }

    private void addSectionTitle(Document doc, String text) throws DocumentException {
        Font sectionFont = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD, DARK_GREEN);
        Paragraph p = new Paragraph(text, sectionFont);
        p.setSpacingAfter(6);
        doc.add(p);
    }

    private PdfPTable createStyledTable(String[] headers) {
        PdfPTable table = new PdfPTable(headers.length);
        table.setWidthPercentage(100);
        Font headerFont = new Font(Font.FontFamily.HELVETICA, 9, Font.BOLD, BaseColor.WHITE);
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Paragraph(header, headerFont));
            cell.setBackgroundColor(DARK_GREEN);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(6);
            table.addCell(cell);
        }
        return table;
    }

    private void addStyledRow(PdfPTable table, String[] values, boolean alt) {
        Font cellFont = new Font(Font.FontFamily.HELVETICA, 8.5f, Font.NORMAL, BaseColor.BLACK);
        for (String val : values) {
            PdfPCell cell = new PdfPCell(new Paragraph(val != null ? val : "", cellFont));
            if (alt) {
                cell.setBackgroundColor(LIGHT_ROW);
            }
            cell.setPadding(5);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
        }
    }

    private String safe(String val) {
        return val != null ? val : "";
    }
}
