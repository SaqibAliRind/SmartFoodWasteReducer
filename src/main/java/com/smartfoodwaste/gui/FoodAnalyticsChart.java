
package com.smartfoodwaste.gui;

import com.smartfoodwaste.model.FoodItem;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;

import org.jfree.data.general.DefaultPieDataset;
import org.jfree.data.category.DefaultCategoryDataset;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class FoodAnalyticsChart extends JFrame {

    public FoodAnalyticsChart(List<FoodItem> foodList) {

        setTitle("Advanced Food Analytics");
        setSize(1000, 700);
        setMinimumSize(new Dimension(800, 600));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        int availableQuantity = 0;
        int usedQuantity = 0;
        int wastedQuantity = 0;

        int totalQuantity = 0;

        Map<String, Integer> categoryData = new TreeMap<>();

        for (FoodItem food : foodList) {

            int quantity = food.getQuantity();

            totalQuantity += quantity;

            String status = food.getStatus();

            if (status.equalsIgnoreCase("Available")) {

                availableQuantity += quantity;

            } else if (status.equalsIgnoreCase("Used")) {

                usedQuantity += quantity;

            } else if (status.equalsIgnoreCase("Wasted")) {

                wastedQuantity += quantity;
            }

            String category = food.getCategory();

            if (category == null || category.trim().isEmpty()) {
                category = "Uncategorized";
            }

            categoryData.put(
                    category,
                    categoryData.getOrDefault(category, 0) + quantity
            );
        }

        int utilizationPercentage = 0;

        if (totalQuantity > 0) {

            utilizationPercentage =
                    (int) ((usedQuantity * 100.0) / totalQuantity);
        }

        // Main Panel

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));

        mainPanel.setBackground(new Color(242, 247, 243));

        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        // Heading

        JLabel heading = new JLabel(
                "ADVANCED FOOD ANALYTICS",
                SwingConstants.CENTER
        );

        heading.setFont(new Font("Arial", Font.BOLD, 25));
        heading.setForeground(new Color(22, 75, 55));

        mainPanel.add(heading, BorderLayout.NORTH);

        // Statistics Panel

        JPanel statsPanel = new JPanel(
                new GridLayout(1, 4, 15, 15)
        );

        statsPanel.setBackground(new Color(242, 247, 243));

        String[] titles = {
            "TOTAL QUANTITY",
            "AVAILABLE",
            "USED",
            "WASTED"
        };

        int[] values = {
            totalQuantity,
            availableQuantity,
            usedQuantity,
            wastedQuantity
        };

        Color[] colors = {
            new Color(22, 75, 55),
            new Color(46, 125, 50),
            new Color(33, 150, 243),
            new Color(229, 57, 53)
        };

        for (int i = 0; i < titles.length; i++) {

            JPanel card = new JPanel(new GridLayout(2, 1, 5, 5));

            card.setBackground(Color.WHITE);

            card.setBorder(
                    BorderFactory.createLineBorder(colors[i], 2)
            );

            JLabel title = new JLabel(
                    titles[i],
                    SwingConstants.CENTER
            );

            title.setFont(new Font("Arial", Font.BOLD, 12));
            title.setForeground(colors[i]);

            JLabel value = new JLabel(
                    String.valueOf(values[i]),
                    SwingConstants.CENTER
            );

            value.setFont(new Font("Arial", Font.BOLD, 28));

            card.add(title);
            card.add(value);

            statsPanel.add(card);
        }

        // Chart Tabs

        JTabbedPane tabs = new JTabbedPane();

        tabs.setFont(new Font("Arial", Font.BOLD, 14));

        // 1. Food Status Pie Chart

        DefaultPieDataset<String> pieDataset =
                new DefaultPieDataset<>();

        pieDataset.setValue("Available", availableQuantity);
        pieDataset.setValue("Used", usedQuantity);
        pieDataset.setValue("Wasted", wastedQuantity);

        JFreeChart pieChart = ChartFactory.createPieChart(
                "Food Quantity Distribution",
                pieDataset,
                true,
                true,
                false
        );

        PiePlot<String> plot =
                (PiePlot<String>) pieChart.getPlot();

        plot.setSectionPaint(
                "Available",
                new Color(46, 125, 50)
        );

        plot.setSectionPaint(
                "Used",
                new Color(33, 150, 243)
        );

        plot.setSectionPaint(
                "Wasted",
                new Color(229, 57, 53)
        );

        plot.setLabelGenerator(
                new StandardPieSectionLabelGenerator(
                        "{0}: {1} ({2})"
                )
        );

        pieChart.setBackgroundPaint(Color.WHITE);

        tabs.addTab(
                "Food Distribution",
                new ChartPanel(pieChart)
        );

        // 2. Used vs Wasted Bar Chart

        DefaultCategoryDataset comparisonDataset =
                new DefaultCategoryDataset();

        comparisonDataset.addValue(
                usedQuantity,
                "Quantity",
                "Used"
        );

        comparisonDataset.addValue(
                wastedQuantity,
                "Quantity",
                "Wasted"
        );

        JFreeChart comparisonChart = ChartFactory.createBarChart(
                "Used vs Wasted Food Quantity",
                "Food Status",
                "Quantity",
                comparisonDataset
        );

        comparisonChart.setBackgroundPaint(Color.WHITE);

        tabs.addTab(
                "Used vs Wasted",
                new ChartPanel(comparisonChart)
        );

        // 3. Category-wise Bar Chart

        DefaultCategoryDataset categoryDataset =
                new DefaultCategoryDataset();

        for (Map.Entry<String, Integer> entry :
                categoryData.entrySet()) {

            categoryDataset.addValue(
                    entry.getValue(),
                    "Quantity",
                    entry.getKey()
            );
        }

        if (categoryData.isEmpty()) {

            categoryDataset.addValue(
                    0,
                    "Quantity",
                    "No Data"
            );
        }

        JFreeChart categoryChart = ChartFactory.createBarChart(
                "Category-wise Food Quantity",
                "Food Category",
                "Quantity",
                categoryDataset
        );

        categoryChart.setBackgroundPaint(Color.WHITE);

        tabs.addTab(
                "Category Analysis",
                new ChartPanel(categoryChart)
        );

        // Bottom Utilization Panel

        JPanel bottomPanel = new JPanel(
                new GridLayout(2, 1, 5, 5)
        );

        bottomPanel.setBackground(Color.WHITE);

        JLabel utilizationLabel = new JLabel(
                "Food Utilization: " + utilizationPercentage + "%",
                SwingConstants.CENTER
        );

        utilizationLabel.setFont(
                new Font("Arial", Font.BOLD, 18)
        );

        utilizationLabel.setForeground(
                new Color(35, 125, 80)
        );

        JProgressBar progressBar = new JProgressBar(0, 100);

        progressBar.setValue(utilizationPercentage);
        progressBar.setStringPainted(true);
        progressBar.setString(utilizationPercentage + "%");
        progressBar.setForeground(new Color(35, 125, 80));

        bottomPanel.add(utilizationLabel);
        bottomPanel.add(progressBar);

        // Layout

        JPanel centerPanel = new JPanel(new BorderLayout(10, 15));

        centerPanel.setBackground(new Color(242, 247, 243));

        centerPanel.add(statsPanel, BorderLayout.NORTH);
        centerPanel.add(tabs, BorderLayout.CENTER);

        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel);

        setVisible(true);
    }
}
