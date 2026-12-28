
package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import javax.swing.*;
import java.awt.*;

public class FoodForm extends JFrame {

    private JTextField idField;
    private JTextField nameField;
    private JTextField categoryField;
    private JTextField quantityField;
    private JTextField expiryField;
    private JComboBox<String> statusBox;

    public FoodForm() {

        setTitle("Add New Food");
        setSize(450, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(7, 2, 10, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));

        panel.add(new JLabel("Food ID:"));
        idField = new JTextField();
        panel.add(idField);

        panel.add(new JLabel("Food Name:"));
        nameField = new JTextField();
        panel.add(nameField);

        panel.add(new JLabel("Category:"));
        categoryField = new JTextField();
        panel.add(categoryField);

        panel.add(new JLabel("Quantity:"));
        quantityField = new JTextField();
        panel.add(quantityField);

        panel.add(new JLabel("Expiry Date:"));
        expiryField = new JTextField();
        expiryField.setToolTipText("Format: YYYY-MM-DD");
        panel.add(expiryField);

        panel.add(new JLabel("Status:"));
        statusBox = new JComboBox<>(
                new String[]{"Available", "Used", "Wasted"}
        );
        panel.add(statusBox);

        JButton saveButton = new JButton("Save Food");
        JButton clearButton = new JButton("Clear");

        panel.add(saveButton);
        panel.add(clearButton);

        saveButton.addActionListener(e -> saveFood());

        clearButton.addActionListener(e -> clearFields());

        add(panel);

        setVisible(true);
    }

    
private void saveFood() {

    try {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String category = categoryField.getText().trim();
        String expiry = expiryField.getText().trim();

        if (id.isEmpty() || name.isEmpty()
                || category.isEmpty() || expiry.isEmpty()
                || quantityField.getText().trim().isEmpty()) {

            JOptionPane.showMessageDialog(
                    this, "Please fill all fields!"
            );
            return;
        }

        if (name.matches(".*\\d.*")) {
            JOptionPane.showMessageDialog(
                    this, "Food name cannot contain numbers!"
            );
            return;
        }
        
        if (category.matches(".*\\d.*")) {
    JOptionPane.showMessageDialog(
            this, "Category cannot contain numbers!"
    );
    return;
}
        if (id.contains(" ")) {
    JOptionPane.showMessageDialog(
            this, "Food ID cannot contain spaces!"
    );
    return;
}

        int quantity = Integer.parseInt(
                quantityField.getText().trim()
        );

        if (quantity <= 0) {
            JOptionPane.showMessageDialog(
                    this, "Quantity must be greater than zero!"
            );
            return;
        }

        java.time.LocalDate expiryDate = java.time.LocalDate.parse(expiry);

if (expiryDate.isBefore(java.time.LocalDate.now())) {
    JOptionPane.showMessageDialog(
            this, "Expiry date cannot be in the past!"
    );
    return;
}

        FoodItem food = new FoodItem(
                id,
                name,
                category,
                quantity,
                expiry,
                statusBox.getSelectedItem().toString()
        );

        FoodManager manager = new FoodManager();

        try {
            manager.addFood(food);

            JOptionPane.showMessageDialog(
                    this, "Food Added Successfully!"
            );

            clearFields();

        } finally {
            manager.closeConnection();
        }

    } catch (NumberFormatException e) {

        JOptionPane.showMessageDialog(
                this, "Please enter a valid quantity!"
        );

    } catch (java.time.format.DateTimeParseException e) {

        JOptionPane.showMessageDialog(
                this, "Expiry date must be YYYY-MM-DD!"
        );

    } catch (Exception e) {

        JOptionPane.showMessageDialog(
                this, "Error: " + e.getMessage()
        );
    }
}


    private void clearFields() {

        idField.setText("");
        nameField.setText("");
        categoryField.setText("");
        quantityField.setText("");
        expiryField.setText("");
        statusBox.setSelectedIndex(0);
    }
}
