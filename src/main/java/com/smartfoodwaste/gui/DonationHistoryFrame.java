
package com.smartfoodwaste.gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

import com.smartfoodwaste.manager.DonationManager;
import com.smartfoodwaste.model.Donation;

public class DonationHistoryFrame extends JFrame {

    private JTable donationTable;
    private DefaultTableModel tableModel;

    public DonationHistoryFrame() {

        setTitle("Food Donation History");
        setSize(900, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        String[] columns = {
            "Donation ID",
            "Food Name",
            "Donor Name",
            "Donor Contact",
            "Quantity",
            "Donation Date",
            "Status"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        donationTable = new JTable(tableModel);

        donationTable.setRowHeight(28);
        donationTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(donationTable);

        JButton refreshButton = new JButton("Refresh");

        refreshButton.addActionListener(e -> loadDonations());

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topPanel.add(refreshButton);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        loadDonations();

        setVisible(true);
    }

    // Load Donations From MongoDB
    private void loadDonations() {

        tableModel.setRowCount(0);

        DonationManager manager = new DonationManager();

        try {

            List<Donation> donationList = manager.getAllDonations();

            for (Donation donation : donationList) {

                Object[] row = {
                    donation.getDonationId(),
                    donation.getFoodName(),
                    donation.getDonorName(),
                    donation.getDonorContact(),
                    donation.getQuantity(),
                    donation.getDonationDate(),
                    donation.getStatus()
                };

                tableModel.addRow(row);
            }

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to load donations: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );

        } finally {

            manager.closeConnection();
        }
    }
}
