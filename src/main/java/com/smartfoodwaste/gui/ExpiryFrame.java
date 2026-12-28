package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class ExpiryFrame extends JFrame {

    public ExpiryFrame() {

        setTitle("Food Expiry Tracking");
        setSize(850, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        String[] columns = {
            "Food Name", "Expiry Date", "Days Left", "Expiry Status"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);

        JTable table = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                for (FoodItem food : foodList) {

                    LocalDate today = LocalDate.now();
                    LocalDate expiry = LocalDate.parse(food.getExpiryDate());

                    long daysLeft = ChronoUnit.DAYS.between(today, expiry);

                    String status;

                    if (daysLeft < 0) {
                        status = "EXPIRED!";
                    } else if (daysLeft == 0) {
                        status = "Expires Today!";
                    } else if (daysLeft <= 3) {
                        status = "Expires Soon!";
                    } else {
                        status = "Safe to Use";
                    }

                    Object[] row = {
                        food.getName(),
                        food.getExpiryDate(),
                        daysLeft,
                        status
                    };

                    model.addRow(row);
                }

            } finally {
                manager.closeConnection();
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this, "Error: " + e.getMessage()
            );
        }

        add(scrollPane, BorderLayout.CENTER);

        setVisible(true);
    }
}