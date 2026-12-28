
package com.smartfoodwaste.gui;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

import com.smartfoodwaste.model.Donation;
import com.smartfoodwaste.manager.DonationManager;

public class DonationForm extends JFrame {

    private JTextField donationIdField;
    private JTextField foodNameField;
    private JTextField donorNameField;
    private JTextField donorContactField;
    private JTextField quantityField;
    private JTextField donationDateField;

    private JComboBox<String> statusCombo;

    public DonationForm() {

        setTitle("Food Donation Management");
        setSize(500, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(9, 2, 10, 12));

        panel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        panel.add(new JLabel("Donation ID:"));
        donationIdField = new JTextField();
        panel.add(donationIdField);

        panel.add(new JLabel("Food Name:"));
        foodNameField = new JTextField();
        panel.add(foodNameField);

        panel.add(new JLabel("Donor Name:"));
        donorNameField = new JTextField();
        panel.add(donorNameField);

        panel.add(new JLabel("Donor Contact:"));
        donorContactField = new JTextField();
        panel.add(donorContactField);

        panel.add(new JLabel("Quantity:"));
        quantityField = new JTextField();
        panel.add(quantityField);

        panel.add(new JLabel("Donation Date (YYYY-MM-DD):"));
        donationDateField = new JTextField(LocalDate.now().toString());
        panel.add(donationDateField);

        panel.add(new JLabel("Donation Status:"));

        String[] statuses = {
            "Pending",
            "Donated",
            "Completed"
        };

        statusCombo = new JComboBox<>(statuses);
        panel.add(statusCombo);

        JButton addButton = new JButton("Add Donation");
        JButton clearButton = new JButton("Clear");

        panel.add(addButton);
        panel.add(clearButton);

        add(panel);

        addButton.addActionListener(e -> addDonation());

        clearButton.addActionListener(e -> clearFields());

        setVisible(true);
    }

    // Save Donation
    private void addDonation() {

        try {

            String donationId = donationIdField.getText().trim();
            String foodName = foodNameField.getText().trim();
            String donorName = donorNameField.getText().trim();
            String donorContact = donorContactField.getText().trim();

            if (donationId.isEmpty()
                    || foodName.isEmpty()
                    || donorName.isEmpty()
                    || donorContact.isEmpty()
                    || quantityField.getText().trim().isEmpty()
                    || donationDateField.getText().trim().isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Please fill all fields!"
                );

                return;
            }

            int quantity = Integer.parseInt(
                    quantityField.getText().trim()
            );

            if (quantity <= 0) {
                JOptionPane.showMessageDialog(
                        this,
                        "Quantity must be greater than zero!"
                );
                return;
            }

            LocalDate.parse(donationDateField.getText().trim());

            String donationDate = donationDateField.getText().trim();
            String status = (String) statusCombo.getSelectedItem();

            Donation donation = new Donation(
                    donationId,
                    foodName,
                    donorName,
                    donorContact,
                    quantity,
                    donationDate,
                    status
            );

            DonationManager manager = new DonationManager();

            try {
                manager.addDonation(donation);
            } finally {
                manager.closeConnection();
            }

            JOptionPane.showMessageDialog(
                    this,
                    "Donation Added Successfully!"
            );

            clearFields();

        } catch (NumberFormatException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid quantity!"
            );

        } catch (java.time.format.DateTimeParseException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Date format must be YYYY-MM-DD!"
            );

        } catch (IllegalArgumentException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage()
            );

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + ex.getMessage()
            );
        }
    }

    // Clear Fields
    private void clearFields() {

        donationIdField.setText("");
        foodNameField.setText("");
        donorNameField.setText("");
        donorContactField.setText("");
        quantityField.setText("");
        donationDateField.setText(LocalDate.now().toString());

        statusCombo.setSelectedIndex(0);
    }
}
