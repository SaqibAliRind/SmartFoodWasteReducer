package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import javax.swing.*;
import java.awt.*;

public class SearchFoodFrame extends JFrame {

    private JTextField idField;
    private JTextArea resultArea;

    public SearchFoodFrame() {

        setTitle("Search Food");
        setSize(550, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel topPanel = new JPanel(new GridLayout(1, 3, 10, 10));
        topPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        idField = new JTextField();

        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");

        topPanel.add(idField);
        topPanel.add(searchButton);
        topPanel.add(clearButton);

        resultArea = new JTextArea();
        resultArea.setFont(new Font("Arial", Font.PLAIN, 16));
        resultArea.setEditable(false);
        resultArea.setMargin(new Insets(15, 15, 15, 15));

        searchButton.addActionListener(e -> searchFood());

        clearButton.addActionListener(e -> {
            idField.setText("");
            resultArea.setText("");
        });

        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(resultArea), BorderLayout.CENTER);

        setVisible(true);
    }

    private void searchFood() {

        String id = idField.getText().trim();

        if (id.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this, "Please enter Food ID!"
            );
            return;
        }

        FoodManager manager = new FoodManager();

        try {
            FoodItem foundFood = null;

            for (FoodItem food : manager.getAllFood()) {
                if (food.getId().equalsIgnoreCase(id)) {
                    foundFood = food;
                    break;
                }
            }

            if (foundFood != null) {

                resultArea.setText(
                        "===== FOOD DETAILS =====\n\n"
                        + "Food ID: " + foundFood.getId() + "\n"
                        + "Food Name: " + foundFood.getName() + "\n"
                        + "Category: " + foundFood.getCategory() + "\n"
                        + "Quantity: " + foundFood.getQuantity() + "\n"
                        + "Expiry Date: " + foundFood.getExpiryDate() + "\n"
                        + "Status: " + foundFood.getStatus()
                );

            } else {

                resultArea.setText("Food not found!");
            }

        } catch (Exception e) {

            resultArea.setText("Error: " + e.getMessage());

        } finally {
            manager.closeConnection();
        }
    }
}