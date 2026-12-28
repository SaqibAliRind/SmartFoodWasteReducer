package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import javax.swing.*;
import java.awt.*;

public class DeleteFoodFrame extends JFrame {

    private JTextField idField;

    public DeleteFoodFrame() {

        setTitle("Delete Food");
        setSize(400, 220);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 25, 30, 25));

        panel.add(new JLabel("Food ID:"));

        idField = new JTextField();
        panel.add(idField);

        JButton deleteButton = new JButton("Delete Food");
        JButton clearButton = new JButton("Clear");

        panel.add(deleteButton);
        panel.add(clearButton);

        deleteButton.addActionListener(e -> deleteFood());
        clearButton.addActionListener(e -> idField.setText(""));

        add(panel);
        setVisible(true);
    }

    private void deleteFood() {

        String id = idField.getText().trim();

        if (id.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this, "Please enter Food ID!"
            );
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this food?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            FoodManager manager = new FoodManager();

            try {
                manager.deleteFood(id);

                JOptionPane.showMessageDialog(
                        this, "Delete request completed!"
                );

                idField.setText("");

            } finally {
                manager.closeConnection();
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this, "Error: " + e.getMessage()
            );
        }
    }
}