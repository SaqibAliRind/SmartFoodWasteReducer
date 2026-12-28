package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import javax.swing.*;
import java.awt.*;

public class UpdateFoodFrame extends JFrame {

    private JTextField idField;
    private JTextField quantityField;

    public UpdateFoodFrame() {

        setTitle("Update Food Quantity");
        setSize(450, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 25, 30, 25));

        panel.add(new JLabel("Food ID:"));
        idField = new JTextField();
        panel.add(idField);

        panel.add(new JLabel("New Quantity:"));
        quantityField = new JTextField();
        panel.add(quantityField);

        JButton updateButton = new JButton("Update Food");
        JButton clearButton = new JButton("Clear");

        panel.add(updateButton);
        panel.add(clearButton);

        updateButton.addActionListener(e -> updateFood());
        clearButton.addActionListener(e -> clearFields());

        add(panel);
        setVisible(true);
    }

    private void updateFood() {

        try {
            String id = idField.getText().trim();
            String quantityText = quantityField.getText().trim();

            if (id.isEmpty() || quantityText.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this, "Please fill all fields!"
                );
                return;
            }

            int quantity = Integer.parseInt(quantityText);

            if (quantity <= 0) {
                JOptionPane.showMessageDialog(
                        this, "Quantity must be greater than zero!"
                );
                return;
            }

            FoodManager manager = new FoodManager();

            try {
                manager.updateFood(id, quantity);

                JOptionPane.showMessageDialog(
                        this, "Food Updated Successfully!"
                );

                clearFields();

            } finally {
                manager.closeConnection();
            }

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this, "Please enter a valid quantity!"
            );

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this, "Error: " + e.getMessage()
            );
        }
    }

    private void clearFields() {
        idField.setText("");
        quantityField.setText("");
    }
}