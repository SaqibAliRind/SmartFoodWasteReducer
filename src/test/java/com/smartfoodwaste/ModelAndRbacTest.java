package com.smartfoodwaste;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.model.FoodItem;
import com.smartfoodwaste.report.PDFReportGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelAndRbacTest {

    @AfterEach
    void cleanup() {
        UserSession.logout();
    }

    @Test
    void foodItemStoresAndUpdatesFields() {
        FoodItem item = new FoodItem("F1", "Rice", "Grains", 10, "2027-01-15", "Available");
        assertEquals("F1", item.getId());
        assertEquals("Rice", item.getName());
        assertEquals("Grains", item.getCategory());
        assertEquals(10, item.getQuantity());
        assertEquals("2027-01-15", item.getExpiryDate());
        assertEquals("Available", item.getStatus());

        item.setQuantity(4);
        item.setStatus("Used");
        assertEquals(4, item.getQuantity());
        assertEquals("Used", item.getStatus());
    }

    @Test
    void donationStoresAllFields() {
        Donation donation = new Donation("D1", "Bread", "Ali", "0300-1234567", 5, "2026-12-28", "Pending");
        assertEquals("D1", donation.getDonationId());
        assertEquals("Bread", donation.getFoodName());
        assertEquals("Ali", donation.getDonorName());
        assertEquals("0300-1234567", donation.getDonorContact());
        assertEquals(5, donation.getQuantity());
        assertEquals("2026-12-28", donation.getDonationDate());
        assertEquals("Pending", donation.getStatus());
    }

    @Test
    void pdfReportRejectsNonAdmin() {
        UserSession.logout();
        PDFReportGenerator generator = new PDFReportGenerator();
        assertThrows(SecurityException.class, generator::generatePDFReport);
    }
}
