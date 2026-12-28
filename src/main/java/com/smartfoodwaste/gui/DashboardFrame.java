
package com.smartfoodwaste.gui;

import javax.swing.*;
import java.awt.*;
import com.smartfoodwaste.manager.FoodManager;
import com.smartfoodwaste.model.FoodItem;
import java.util.List;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import com.smartfoodwaste.report.PDFReportGenerator;
import com.smartfoodwaste.main.UserSession;

public class DashboardFrame extends JFrame {

    public DashboardFrame() {
         
        if (!UserSession.isLoggedIn()) {

    JOptionPane.showMessageDialog(
            null,
            "Please login first!"
    );

    new LoginFrame();
    dispose();
    return;
}
        
        
        
        setTitle("Smart Food Waste Reducer");
        setSize(900, 600);
        setMinimumSize(new Dimension(850, 550));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(
        BorderFactory.createEmptyBorder(0, 0, 0, 0)
);
        mainPanel.setBackground(new Color(245, 248, 245));

        JLabel heading = new JLabel(
                "SMART FOOD WASTE REDUCER",
                SwingConstants.CENTER
        );

        heading.setFont(new Font("Arial", Font.BOLD, 28));
        heading.setForeground(new Color(30, 100, 60));
        heading.setBorder(
                BorderFactory.createEmptyBorder(25, 10, 25, 10)
        );

        JPanel headerPanel = new JPanel(new GridLayout(2, 1));

headerPanel.setBackground(new Color(245, 248, 245));

JLabel subtitle = new JLabel(
        "Manage Food Inventory | Track Expiry | Reduce Waste",
        SwingConstants.CENTER
);

subtitle.setFont(new Font("Arial", Font.PLAIN, 15));
subtitle.setForeground(new Color(90, 110, 95));

headerPanel.add(heading);
headerPanel.add(subtitle);

JPanel topHeader = new JPanel(new BorderLayout());

topHeader.setBackground(Color.WHITE);
topHeader.setBorder(
        BorderFactory.createEmptyBorder(20, 30, 20, 30)
);

JLabel welcome = new JLabel("Welcome to Smart Food Waste Reducer");

welcome.setFont(new Font("Arial", Font.BOLD, 23));
welcome.setForeground(new Color(30, 80, 55));

JLabel description = new JLabel(
        "Monitor inventory, track expiry dates and minimize food waste."
);
JLabel dateTimeLabel = new JLabel();

JButton logoutButton = new JButton("Logout");

logoutButton.setFont(new Font("Arial", Font.BOLD, 13));
logoutButton.setBackground(new Color(190, 55, 55));
logoutButton.setForeground(Color.WHITE);
logoutButton.setFocusPainted(false);
logoutButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

logoutButton.addActionListener(e -> {

    int choice = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to logout?",
            "Logout",
            JOptionPane.YES_NO_OPTION
    );

    if (choice == JOptionPane.YES_OPTION) {

        UserSession.logout();

        dispose();

        new LoginFrame();
    }
});

dateTimeLabel.setFont(new Font("Arial", Font.BOLD, 14));
dateTimeLabel.setForeground(new Color(22, 75, 55));
dateTimeLabel.setHorizontalAlignment(SwingConstants.RIGHT);
description.setFont(new Font("Arial", Font.PLAIN, 13));
description.setForeground(Color.GRAY);

JPanel headerText = new JPanel(new GridLayout(2, 1, 5, 5));
headerText.setBackground(Color.WHITE);

headerText.add(welcome);
headerText.add(description);
topHeader.add(headerText, BorderLayout.WEST);

JPanel headerRight = new JPanel(
        new FlowLayout(FlowLayout.RIGHT, 10, 5)
);

headerRight.setBackground(Color.WHITE);

headerRight.add(dateTimeLabel);
headerRight.add(logoutButton);

topHeader.add(headerRight, BorderLayout.EAST);
javax.swing.Timer clockTimer = new javax.swing.Timer(1000, e -> {

    String currentDateTime =
            java.time.LocalDateTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern(
                            "dd MMM yyyy | hh:mm:ss a"
                    )
            );

    dateTimeLabel.setText(currentDateTime);
});

clockTimer.start();

mainPanel.add(topHeader, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(
        new GridLayout(14, 1, 10, 12)
);

centerPanel.setBackground(new Color(22, 75, 55));

centerPanel.setBorder(
        BorderFactory.createEmptyBorder(25, 15, 25, 15)
);

centerPanel.setPreferredSize(new Dimension(220, 0));

        JButton addButton = new JButton("Add Food");
        JButton viewButton = new JButton("View Food");
        JButton expiryButton = new JButton("Expiry Tracking");
        JButton suggestionButton = new JButton("Smart Suggestions");
        JButton updateButton = new JButton("Update Food");
        JButton deleteButton = new JButton("Delete Food");
        JButton searchButton = new JButton("Search Food");
        JButton statisticsButton = new JButton("Dashboard Statistics");
        JButton refreshButton = new JButton("Refresh Dashboard");
        JButton analyticsButton = new JButton("Food Analytics");
        JButton reportButton = new JButton("PDF Reports");
        JButton donationButton = new JButton("Food Donation");
        JButton donationHistoryButton = new JButton("Donation History");
        JButton recipeButton = new JButton("Recipe Suggestions");

        JButton[] buttons = {
            addButton, viewButton, expiryButton, suggestionButton,updateButton,deleteButton,
            searchButton,statisticsButton,refreshButton,analyticsButton,reportButton,
            donationButton,donationHistoryButton,recipeButton
        };

        for (JButton button : buttons) {

    button.setFont(new Font("Arial", Font.BOLD, 15));
    button.setBackground(new Color(22, 75, 55));
    button.setForeground(Color.WHITE);

    button.setFocusPainted(false);
    button.setBorderPainted(false);
    button.setHorizontalAlignment(SwingConstants.LEFT);

    button.setBorder(
            BorderFactory.createEmptyBorder(15, 18, 15, 10)
    );

    button.setCursor(new Cursor(Cursor.HAND_CURSOR));

    centerPanel.add(button);
}
        
        // Role-Based Access Control

boolean admin = UserSession.isAdmin();

// Admin-only buttons
addButton.setEnabled(admin);
updateButton.setEnabled(admin);
deleteButton.setEnabled(admin);
reportButton.setEnabled(admin);
donationHistoryButton.setEnabled(admin);

// Normal users can view inventory and use permitted features
viewButton.setEnabled(true);
expiryButton.setEnabled(true);
suggestionButton.setEnabled(true);
searchButton.setEnabled(true);
statisticsButton.setEnabled(true);
refreshButton.setEnabled(true);
analyticsButton.setEnabled(true);
donationButton.setEnabled(true);
recipeButton.setEnabled(true);



        // Open Food Form
        addButton.addActionListener(e -> {
            new FoodForm();
        });
        
        viewButton.addActionListener(e -> {
          new ViewFoodFrame();
        });
        
        expiryButton.addActionListener(e -> {
          new ExpiryFrame();
        });
        
        suggestionButton.addActionListener(e -> {
          new SuggestionFrame();
        });
        
        updateButton.addActionListener(e -> {
          new UpdateFoodFrame();
        });
        
        deleteButton.addActionListener(e -> {
    new DeleteFoodFrame();
});
        statisticsButton.addActionListener(e -> {
    new StatisticsFrame();
});
        
        searchButton.addActionListener(e -> {
    new SearchFoodFrame();
});
        refreshButton.addActionListener(e -> {
    refreshDashboard();
});
        
        JLabel welcomeLabel = new JLabel(
        "Welcome to Smart Food Waste Management System",
        SwingConstants.CENTER
);

welcomeLabel.setFont(new Font("Arial", Font.BOLD, 16));
welcomeLabel.setForeground(new Color(60, 90, 70));

JPanel contentPanel = new JPanel(new BorderLayout());
contentPanel.setBackground(new Color(242, 247, 243));
contentPanel.setBorder(
        BorderFactory.createEmptyBorder(25, 25, 25, 25)
);

contentPanel.setBackground(new Color(245, 248, 245));

JPanel statsPanel = new JPanel(
        new GridLayout(2, 2, 20, 20)
);

statsPanel.setBackground(new Color(242, 247, 243));

int total = 0;
int available = 0;
int used = 0;
int wasted = 0;
int savedQuantity = 0;
int totalQuantity = 0;

try {
    FoodManager manager = new FoodManager();

    try {
        List<FoodItem> foodList = manager.getAllFood();

        total = foodList.size();
        for (FoodItem food : foodList) {
         totalQuantity += food.getQuantity();
        }

        for (FoodItem food : foodList) {

            String status = food.getStatus();

            if (status.equalsIgnoreCase("Available")) {
                available++;
            } else if (status.equalsIgnoreCase("Used")) {
                used++;
                savedQuantity += food.getQuantity();
            } else if (status.equalsIgnoreCase("Wasted")) {
                wasted++;
            }
        }

    } finally {
        manager.closeConnection();
    }

} catch (Exception e) {
    JOptionPane.showMessageDialog(
            this, "Statistics Error: " + e.getMessage()
    );
}

analyticsButton.addActionListener(e -> {

    FoodManager chartManager = new FoodManager();

    try {

        List<FoodItem> chartFoodList =
                chartManager.getAllFood();

        new FoodAnalyticsChart(chartFoodList);

    } catch (Exception ex) {

        JOptionPane.showMessageDialog(
                this,
                "Analytics Error: " + ex.getMessage()
        );

    } finally {

        chartManager.closeConnection();
    }
});

reportButton.addActionListener(e -> {

    PDFReportGenerator report = new PDFReportGenerator();

    report.generatePDFReport();

    JOptionPane.showMessageDialog(
            this,
            "PDF Report Generated Successfully!\nCheck your project folder.",
            "PDF Report",
            JOptionPane.INFORMATION_MESSAGE
    );

});

donationButton.addActionListener(e -> {
    new DonationForm();
});


donationHistoryButton.addActionListener(e -> {
    new DonationHistoryFrame();
});

// Open Recipe Suggestions
recipeButton.addActionListener(e -> {
    new RecipeSuggestionFrame();
});

String[] titles = {
    "TOTAL FOOD ITEMS",
    "AVAILABLE FOOD",
    "USED FOOD",
    "WASTED FOOD"
};

int[] values = {total, available, used, wasted};

Color[] colors = {
    new Color(35, 125, 80),
    new Color(45, 140, 100),
    new Color(60, 110, 170),
    new Color(190, 75, 65)
};

for (int i = 0; i < titles.length; i++) {

    JPanel card = new JPanel(new GridLayout(2, 1, 5, 5));

    card.setBackground(Color.WHITE);
    card.setBorder(
            BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(colors[i], 2),
                    BorderFactory.createEmptyBorder(20, 15, 20, 15)
            )
    );

    JLabel title = new JLabel(titles[i], SwingConstants.CENTER);
    title.setFont(new Font("Arial", Font.BOLD, 14));
    title.setForeground(colors[i]);

    JLabel value = new JLabel(
            String.valueOf(values[i]),
            SwingConstants.CENTER
    );

    value.setFont(new Font("Arial", Font.BOLD, 30));
    value.setForeground(new Color(40, 50, 45));

    card.add(title);
    card.add(value);

    statsPanel.add(card);
}

String[] columns = {
    "Food ID", "Food Name", "Category",
    "Quantity", "Status", "Expiry Date"
};

Object[][] tableData;

try {
    FoodManager manager = new FoodManager();

    try {
        List<FoodItem> foodList = manager.getAllFood();

        int start = Math.max(0, foodList.size() - 5);

int displayCount = foodList.size() - start;

tableData = new Object[displayCount][6];

        for (int i = 0; i < displayCount; i++) {
            FoodItem food = foodList.get(start + i);

            tableData[i][0] = food.getId();
            tableData[i][1] = food.getName();
            tableData[i][2] = food.getCategory();
            tableData[i][3] = food.getQuantity();
            tableData[i][4] = food.getStatus();
            tableData[i][5] = food.getExpiryDate();
        }

    } finally {
        manager.closeConnection();
    }

} catch (Exception e) {
    tableData = new Object[0][6];
    JOptionPane.showMessageDialog(
            this, "Table Error: " + e.getMessage()
    );
}

JTable foodTable = new JTable(tableData, columns);

foodTable.setRowHeight(30);
foodTable.setSelectionBackground(new Color(200, 230, 210));
foodTable.setSelectionForeground(new Color(22, 75, 55));

foodTable.setShowGrid(false);
foodTable.setIntercellSpacing(new Dimension(0, 5));

foodTable.setFillsViewportHeight(true);

foodTable.setAutoCreateRowSorter(true);
foodTable.getColumnModel().getColumn(0).setPreferredWidth(80);
foodTable.getColumnModel().getColumn(1).setPreferredWidth(150);
foodTable.getColumnModel().getColumn(2).setPreferredWidth(110);
foodTable.getColumnModel().getColumn(3).setPreferredWidth(80);
foodTable.getColumnModel().getColumn(4).setPreferredWidth(100);
foodTable.getColumnModel().getColumn(5).setPreferredWidth(120);

foodTable.setFont(new Font("Arial", Font.PLAIN, 13));
foodTable.getTableHeader().setFont(
        new Font("Arial", Font.BOLD, 13)
);

foodTable.getTableHeader().setBackground(
        new Color(22, 75, 55)
);

foodTable.getTableHeader().setForeground(Color.WHITE);

JScrollPane tableScroll = new JScrollPane(foodTable);

JPanel tablePanel = new JPanel(new BorderLayout(10, 10));
tablePanel.setBackground(new Color(242, 247, 243));

JLabel tableTitle = new JLabel("Recent Food Items");
tableTitle.setFont(new Font("Arial", Font.BOLD, 18));

tablePanel.add(tableTitle, BorderLayout.NORTH);
tablePanel.add(tableScroll, BorderLayout.CENTER);

JPanel dashboardBody = new JPanel(new BorderLayout(20, 25));

dashboardBody.setBackground(new Color(242, 247, 243));

dashboardBody.add(statsPanel, BorderLayout.NORTH);
dashboardBody.add(tablePanel, BorderLayout.CENTER);



JPanel impactPanel = new JPanel(new BorderLayout(10, 10));
int utilizationPercentage = 0;

if (totalQuantity > 0) {
    utilizationPercentage =
            (int) ((savedQuantity * 100.0) / totalQuantity);
}

impactPanel.setBackground(new Color(225, 240, 228));

impactPanel.setBorder(
        BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(35, 125, 80), 2),
                BorderFactory.createEmptyBorder(15, 20, 15, 20)
        )
);

JLabel impactTitle = new JLabel("🌱 FOOD WASTE IMPACT");

impactTitle.setFont(new Font("Arial", Font.BOLD, 17));
impactTitle.setForeground(new Color(22, 75, 55));

JLabel impactValue = new JLabel(
        savedQuantity + " Units of Food Utilized",
        SwingConstants.CENTER
);

impactValue.setFont(new Font("Arial", Font.BOLD, 23));
impactValue.setForeground(new Color(35, 125, 80));

JLabel impactDescription = new JLabel(
        "Total quantity of food successfully marked as Used.",
        SwingConstants.CENTER
);

impactDescription.setFont(new Font("Arial", Font.PLAIN, 13));

impactPanel.add(impactTitle, BorderLayout.NORTH);
JProgressBar impactProgress = new JProgressBar(0, 100);

impactProgress.setValue(utilizationPercentage);
impactProgress.setStringPainted(true);
impactProgress.setString(utilizationPercentage + "%");
impactProgress.setForeground(new Color(35, 125, 80));
impactProgress.setBorderPainted(false);
impactProgress.setPreferredSize(new Dimension(300, 25));
impactProgress.setFont(new Font("Arial", Font.BOLD, 12));
impactProgress.setForeground(new Color(22, 130, 75));
impactProgress.setBackground(new Color(210, 225, 215));
impactProgress.setBackground(Color.WHITE);

impactPanel.add(impactProgress, BorderLayout.CENTER);
JPanel impactCenter = new JPanel(new GridLayout(2, 1, 5, 10));

impactCenter.setBackground(new Color(225, 240, 228));

impactCenter.add(impactValue);
impactCenter.add(impactProgress);

impactPanel.add(impactCenter, BorderLayout.CENTER);

JLabel utilizationLabel = new JLabel(
        "Food Utilization: " + utilizationPercentage + "%",
        SwingConstants.CENTER
);

utilizationLabel.setFont(new Font("Arial", Font.BOLD, 16));
utilizationLabel.setForeground(new Color(35, 125, 80));
JPanel impactBottom = new JPanel(new GridLayout(2, 1, 5, 5));

impactBottom.setBackground(new Color(225, 240, 228));

impactBottom.add(impactDescription);
impactBottom.add(utilizationLabel);

impactPanel.add(impactBottom, BorderLayout.SOUTH);

JPanel centerContent = new JPanel(new BorderLayout(15, 15));

centerContent.setBackground(new Color(242, 247, 243));

centerContent.add(dashboardBody, BorderLayout.CENTER);
centerContent.add(impactPanel, BorderLayout.SOUTH);

contentPanel.add(centerContent, BorderLayout.CENTER);

int expiredCount = 0;
int todayCount = 0;
int soonCount = 0;
int lowStockCount = 0;


try {
    FoodManager manager = new FoodManager();

    try {
        List<FoodItem> foodList = manager.getAllFood();

        LocalDate today = LocalDate.now();

        for (FoodItem food : foodList) {
               
            if (food.getQuantity() <= 5) {
                lowStockCount++;
            }
            LocalDate expiry = LocalDate.parse(food.getExpiryDate());

            long daysLeft = ChronoUnit.DAYS.between(today, expiry);

            if (daysLeft < 0) {
                expiredCount++;
            } else if (daysLeft == 0) {
                todayCount++;
            } else if (daysLeft <= 3) {
                soonCount++;
            }
        }

    } finally {
        manager.closeConnection();
    }

} catch (Exception e) {
    JOptionPane.showMessageDialog(
            this, "Expiry Alert Error: " + e.getMessage()
    );
}

JPanel expiryPanel = new JPanel(
        new GridLayout(1, 4, 10, 10)
);

expiryPanel.setBackground(Color.WHITE);

JLabel expiredLabel = new JLabel(
        "EXPIRED: " + expiredCount,
        SwingConstants.CENTER
);

JLabel todayLabel = new JLabel(
        "EXPIRES TODAY: " + todayCount,
        SwingConstants.CENTER
);

JLabel soonLabel = new JLabel(
        "EXPIRING SOON: " + soonCount,
        SwingConstants.CENTER
);
soonLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));

soonLabel.setToolTipText(
        "Click to view food items expiring within 3 days"
);


soonLabel.addMouseListener(new java.awt.event.MouseAdapter() {
    @Override
    public void mouseClicked(java.awt.event.MouseEvent e) {

        StringBuilder details = new StringBuilder();

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                LocalDate today = LocalDate.now();

                for (FoodItem food : foodList) {

                    LocalDate expiry =
                            LocalDate.parse(food.getExpiryDate());

                    long daysLeft =
                            ChronoUnit.DAYS.between(today, expiry);

                    if (daysLeft >= 0 && daysLeft <= 3) {
                        details.append("Food: ")
                                .append(food.getName())
                                .append("\nExpiry: ")
                                .append(food.getExpiryDate())
                                .append("\nDays Left: ")
                                .append(daysLeft)
                                .append("\n\n");
                    }
                }

            } finally {
                manager.closeConnection();
            }

            if (details.length() == 0) {
                details.append("No food items expiring within 3 days.");
            }

            JOptionPane.showMessageDialog(
                     DashboardFrame.this,
                    details.toString(),
                    "Expiring Food Details",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                     DashboardFrame.this,
                    "Error: " + ex.getMessage()
            );
        }
    }
});
todayLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));

todayLabel.setToolTipText(
        "Click to view food items expiring today"
);

todayLabel.addMouseListener(new java.awt.event.MouseAdapter() {
    @Override
    public void mouseClicked(java.awt.event.MouseEvent e) {

        StringBuilder details = new StringBuilder();

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                LocalDate today = LocalDate.now();

                for (FoodItem food : foodList) {

                    LocalDate expiry =
                            LocalDate.parse(food.getExpiryDate());

                    if (expiry.equals(today)) {
                        details.append("Food: ")
                                .append(food.getName())
                                .append("\nExpiry: ")
                                .append(food.getExpiryDate())
                                .append("\n\n");
                    }
                }

            } finally {
                manager.closeConnection();
            }

            if (details.length() == 0) {
                details.append("No food items expiring today.");
            }

            JOptionPane.showMessageDialog(
                    DashboardFrame.this,
                    details.toString(),
                    "Today's Expiring Food",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    DashboardFrame.this,
                    "Error: " + ex.getMessage()
            );
        }
    }
});
expiredLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));

expiredLabel.setToolTipText(
        "Click to view expired food items"
);

expiredLabel.addMouseListener(new java.awt.event.MouseAdapter() {
    @Override
    public void mouseClicked(java.awt.event.MouseEvent e) {

        StringBuilder details = new StringBuilder();

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                LocalDate today = LocalDate.now();

                for (FoodItem food : foodList) {

                    LocalDate expiry =
                            LocalDate.parse(food.getExpiryDate());

                    long daysLeft =
                            ChronoUnit.DAYS.between(today, expiry);

                    if (daysLeft < 0) {
                        details.append("Food: ")
                                .append(food.getName())
                                .append("\nExpiry: ")
                                .append(food.getExpiryDate())
                                .append("\nDays Expired: ")
                                .append(Math.abs(daysLeft))
                                .append("\n\n");
                    }
                }

            } finally {
                manager.closeConnection();
            }

            if (details.length() == 0) {
                details.append("No expired food items found.");
            }

            JOptionPane.showMessageDialog(
                    DashboardFrame.this,
                    details.toString(),
                    "Expired Food Details",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    DashboardFrame.this,
                    "Error: " + ex.getMessage()
            );
        }
    }
});
expiredLabel.setForeground(new Color(190, 55, 55));
todayLabel.setForeground(new Color(200, 130, 30));
soonLabel.setForeground(new Color(35, 125, 80));

for (JLabel label : new JLabel[]{
    expiredLabel, todayLabel, soonLabel
}) {
    label.setFont(new Font("Arial", Font.BOLD, 13));
    expiryPanel.add(label);
}



JPanel quickActions = new JPanel(
        new FlowLayout(FlowLayout.CENTER, 15, 10)
);

quickActions.setBackground(new Color(242, 247, 243));

JButton quickAdd = new JButton(" + Add Food ");
JButton quickView = new JButton(" View Food ");
JButton quickSearch = new JButton(" Search Food ");

JButton[] quickButtons = {
    quickAdd, quickView, quickSearch
};
// Quick Action Permissions
quickAdd.setEnabled(UserSession.isAdmin());
quickView.setEnabled(true);
quickSearch.setEnabled(true);

for (JButton button : quickButtons) {
    button.setFont(new Font("Arial", Font.BOLD, 13));
    button.setBackground(new Color(22, 75, 55));
    button.setForeground(Color.WHITE);
    button.setFocusPainted(false);
    button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    quickActions.add(button);
}

quickAdd.addActionListener(e -> new FoodForm());
quickView.addActionListener(e -> new ViewFoodFrame());
quickSearch.addActionListener(e -> new SearchFoodFrame());
contentPanel.add(quickActions, BorderLayout.SOUTH);
JPanel tipPanel = new JPanel(new BorderLayout());

tipPanel.setBackground(new Color(225, 240, 228));

tipPanel.setBorder(
        BorderFactory.createEmptyBorder(12, 15, 12, 15)
);

JLabel tipTitle = new JLabel("🌱 FOOD SAVING TIP");

tipTitle.setFont(new Font("Arial", Font.BOLD, 14));
tipTitle.setForeground(new Color(22, 75, 55));

JLabel tipText = new JLabel(
        "Store food properly and check expiry dates regularly to reduce waste."
);

tipText.setFont(new Font("Arial", Font.PLAIN, 13));

tipPanel.add(tipTitle, BorderLayout.NORTH);
tipPanel.add(tipText, BorderLayout.CENTER);
contentPanel.add(tipPanel, BorderLayout.EAST);
contentPanel.add(expiryPanel, BorderLayout.NORTH);
JLabel lowStockLabel = new JLabel(
        "LOW STOCK ITEMS: " + lowStockCount,
        SwingConstants.CENTER
);

lowStockLabel.setFont(new Font("Arial", Font.BOLD, 13));
lowStockLabel.setForeground(new Color(190, 100, 30));
lowStockLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));

lowStockLabel.setToolTipText(
        "Click to view food items with quantity 5 or less"
);

lowStockLabel.addMouseListener(new java.awt.event.MouseAdapter() {
    @Override
    public void mouseClicked(java.awt.event.MouseEvent e) {

        StringBuilder details = new StringBuilder();

        try {
            FoodManager manager = new FoodManager();

            try {
                List<FoodItem> foodList = manager.getAllFood();

                for (FoodItem food : foodList) {

                    if (food.getQuantity() <= 5) {
                        details.append("Food: ")
                                .append(food.getName())
                                .append("\nQuantity: ")
                                .append(food.getQuantity())
                                .append("\n\n");
                    }
                }

            } finally {
                manager.closeConnection();
            }

            if (details.length() == 0) {
                details.append("No low stock items found.");
            }

            JOptionPane.showMessageDialog(
                    DashboardFrame.this,
                    details.toString(),
                    "Low Stock Details",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    DashboardFrame.this,
                    "Error: " + ex.getMessage()
            );
        }
    }
});
expiryPanel.add(lowStockLabel);

JPanel sidebar = new JPanel(new BorderLayout());

sidebar.setBackground(new Color(22, 75, 55));
sidebar.setPreferredSize(new Dimension(240, 0));

JLabel logo = new JLabel(
        "<html><center>🌿 SMART FOOD<br>WASTE REDUCER</center></html>",
        SwingConstants.CENTER
);

logo.setFont(new Font("Arial", Font.BOLD, 19));
logo.setForeground(Color.WHITE);

logo.setBorder(
        BorderFactory.createEmptyBorder(30, 10, 30, 10)
);

sidebar.add(logo, BorderLayout.NORTH);
sidebar.add(centerPanel, BorderLayout.CENTER);

mainPanel.add(sidebar, BorderLayout.WEST);

mainPanel.add(contentPanel, BorderLayout.CENTER);

        JLabel footer = new JLabel(
                "Reduce Food Waste | Save Food | Save Life",
                SwingConstants.CENTER
        );

        footer.setFont(new Font("Arial", Font.BOLD, 14));
footer.setForeground(new Color(30, 100, 60));
footer.setBorder(
        BorderFactory.createEmptyBorder(20, 10, 20, 10)
);

        mainPanel.add(footer, BorderLayout.SOUTH);

        add(mainPanel);

        setVisible(true);
    }

    private void refreshDashboard() {
        dispose();
        new DashboardFrame();
    }
}
