
package com.smartfoodwaste.report;

import com.smartfoodwaste.main.UserSession;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Font;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Element;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.PdfPageEventHelper;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.ColumnText;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfPCell;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;

import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class PDFReportGenerator {

    class ReportFooter extends PdfPageEventHelper {

        @Override
        public void onEndPage(PdfWriter writer, Document document) {

            PdfContentByte canvas = writer.getDirectContent();

            Phrase footer = new Phrase(
                    "Smart Food Waste Reducer | Page "
                    + writer.getPageNumber()
            );

            ColumnText.showTextAligned(
                    canvas,
                    Element.ALIGN_CENTER,
                    footer,
                    (document.right() + document.left()) / 2,
                    document.bottom() - 20,
                    0
            );
        }
    }

    public void generatePDFReport() {
        if (!UserSession.isAdmin()) {
    throw new SecurityException(
            "Access Denied! Only Admin can generate PDF reports."
    );
}

        Document document = new Document();
        FoodManager manager = new FoodManager();

        try {

            PdfWriter writer = PdfWriter.getInstance(
                    document,
                    new FileOutputStream("FoodWasteReport.pdf")
            );

            writer.setPageEvent(new ReportFooter());

            document.open();

            // Fetch food records from MongoDB
            List<FoodItem> foodList = manager.getAllFood();

            // Report Title

            Font titleFont = new Font(
                    Font.FontFamily.HELVETICA,
                    20,
                    Font.BOLD,
                    BaseColor.GREEN
            );

            Paragraph title = new Paragraph(
                    "SMART FOOD WASTE REDUCER",
                    titleFont
            );

            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Food Waste Report"));
            document.add(new Paragraph("Generated Date: " + LocalDate.now()));

            // Total Records

            document.add(new Paragraph(" "));
            document.add(new Paragraph("REPORT SUMMARY"));

            document.add(new Paragraph(
                    "Total Food Records: " + foodList.size()
            ));

            int totalQuantity = 0;

            for (FoodItem food : foodList) {
                totalQuantity += food.getQuantity();
            }

            document.add(new Paragraph(
                    "Total Food Quantity: " + totalQuantity
            ));

            // Status Summary

            int availableCount = 0;
            int usedCount = 0;
            int wastedCount = 0;

            for (FoodItem food : foodList) {

                String status = food.getStatus();

                if (status.equalsIgnoreCase("Available")) {
                    availableCount++;
                } else if (status.equalsIgnoreCase("Used")) {
                    usedCount++;
                } else if (status.equalsIgnoreCase("Wasted")) {
                    wastedCount++;
                }
            }

            document.add(new Paragraph(
                    "Available Food Records: " + availableCount
            ));

            document.add(new Paragraph(
                    "Used Food Records: " + usedCount
            ));

            document.add(new Paragraph(
                    "Wasted Food Records: " + wastedCount
            ));

            // Expiry Summary

            int expiredCount = 0;
            int expiringSoonCount = 0;

            for (FoodItem food : foodList) {

                LocalDate expiryDate = LocalDate.parse(
                        food.getExpiryDate()
                );

                long daysLeft = ChronoUnit.DAYS.between(
                        LocalDate.now(),
                        expiryDate
                );

                if (daysLeft < 0) {
                    expiredCount++;
                } else if (daysLeft <= 7) {
                    expiringSoonCount++;
                }
            }

            document.add(new Paragraph(" "));
            document.add(new Paragraph("EXPIRY SUMMARY"));

            document.add(new Paragraph(
                    "Expired Food Records: " + expiredCount
            ));

            document.add(new Paragraph(
                    "Expiring Within 7 Days: " + expiringSoonCount
            ));

            // Food Inventory Table

            document.add(new Paragraph(" "));
            document.add(new Paragraph("FOOD INVENTORY DETAILS"));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);

            Font headerFont = new Font(
                    Font.FontFamily.HELVETICA,
                    10,
                    Font.BOLD,
                    BaseColor.WHITE
            );

            BaseColor headerColor = new BaseColor(35, 100, 65);

            String[] headers = {
                "Food ID", "Name", "Category",
                "Quantity", "Expiry Date", "Status"
            };

            for (String header : headers) {

                PdfPCell cell = new PdfPCell(
                        new Paragraph(header, headerFont)
                );

                cell.setBackgroundColor(headerColor);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell.setPadding(8);

                table.addCell(cell);
            }

            for (FoodItem food : foodList) {

                String[] rowData = {
                    food.getId(),
                    food.getName(),
                    food.getCategory(),
                    String.valueOf(food.getQuantity()),
                    food.getExpiryDate(),
                    food.getStatus()
                };

                for (String value : rowData) {

                    PdfPCell cell = new PdfPCell(
                            new Paragraph(value)
                    );

                    cell.setPadding(6);
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);

                    table.addCell(cell);
                }
            }

            document.add(table);

            document.close();

            System.out.println(
                    "PDF Report Generated Successfully!"
            );

        } catch (DocumentException | IOException e) {

            throw new RuntimeException(
                    "PDF Generation Error: " + e.getMessage(),
                    e
            );
        } finally {
            manager.closeConnection();
        }
    }
}
