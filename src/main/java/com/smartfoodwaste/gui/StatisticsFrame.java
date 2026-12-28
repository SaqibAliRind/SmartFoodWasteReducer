package com.smartfoodwaste.gui;

import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import javax.swing.*;
import java.awt.*;
import java.util.List;

public class StatisticsFrame extends JFrame {

    public StatisticsFrame() {

        setTitle("Food Dashboard Statistics");
        setSize(700, 450);
getContentPane().setBackground(new Color(245, 248, 245));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(2, 2, 20, 20));

panel.setBackground(new Color(245, 248, 245));
panel.setBorder(
        BorderFactory.createEmptyBorder(30, 30, 30, 30)
);
        panel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JLabel totalLabel = new JLabel("Total Food Items: 0");
        JLabel availableLabel = new JLabel("Available Food: 0");
        JLabel usedLabel = new JLabel("Used Food: 0");
        JLabel wastedLabel = new JLabel("Wasted Food: 0");

        JLabel[] labels = {
            totalLabel, availableLabel, usedLabel, wastedLabel
        };

       Color[] colors = {
    new Color(35, 125, 80),
    new Color(45, 140, 100),
    new Color(60, 110, 170),
    new Color(190, 75, 65)
};

for (int i = 0; i < labels.length; i++) {

    labels[i].setFont(new Font("Arial", Font.BOLD, 18));
    labels[i].setHorizontalAlignment(SwingConstants.CENTER);
    labels[i].setOpaque(true);
    labels[i].setBackground(colors[i]);
    labels[i].setForeground(Color.WHITE);

    panel.add(labels[i]);
}

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                int total = foodList.size();
                int available = 0;
                int used = 0;
                int wasted = 0;

                for (FoodItem food : foodList) {

                    String status = food.getStatus();

                    if (status.equalsIgnoreCase("Available")) {
                        available++;
                    } else if (status.equalsIgnoreCase("Used")) {
                        used++;
                    } else if (status.equalsIgnoreCase("Wasted")) {
                        wasted++;
                    }
                }

                totalLabel.setText("Total Food Items: " + total);
                availableLabel.setText("Available Food: " + available);
                usedLabel.setText("Used Food: " + used);
                wastedLabel.setText("Wasted Food: " + wasted);

            } finally {
                manager.closeConnection();
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this, "Error: " + e.getMessage()
            );
        }

        add(panel);
        setVisible(true);
    }
}