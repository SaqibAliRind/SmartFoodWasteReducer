package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ViewFoodFrame extends JFrame {

    public ViewFoodFrame() {

        setTitle("View Food Items");
        setSize(800, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        String[] columns = {
            "Food ID", "Food Name", "Category",
            "Quantity", "Expiry Date", "Status"
        };

        DefaultTableModel model = new DefaultTableModel(columns, 0);

        JTable table = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                for (FoodItem food : foodList) {

                    Object[] row = {
                        food.getId(),
                        food.getName(),
                        food.getCategory(),
                        food.getQuantity(),
                        food.getExpiryDate(),
                        food.getStatus()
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