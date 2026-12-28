
package com.smartfoodwaste.gui;

import javax.swing.*;
import java.awt.*;
import java.util.List;

import com.smartfoodwaste.service.RecipeSuggestionEngine;

public class RecipeSuggestionFrame extends JFrame {

    private JTextArea recipeArea;

    public RecipeSuggestionFrame() {

        setTitle("Smart Recipe Suggestions");
        setSize(650, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        recipeArea = new JTextArea();
        recipeArea.setEditable(false);
        recipeArea.setFont(new Font("Arial", Font.PLAIN, 16));
        recipeArea.setLineWrap(true);
        recipeArea.setWrapStyleWord(true);

        JScrollPane scrollPane = new JScrollPane(recipeArea);

        JButton refreshButton = new JButton("Refresh Suggestions");

        refreshButton.addActionListener(e -> loadRecipes());

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topPanel.add(refreshButton);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        loadRecipes();

        setVisible(true);
    }

    // Load Recipe Suggestions
    private void loadRecipes() {

        recipeArea.setText("");

        RecipeSuggestionEngine engine = new RecipeSuggestionEngine();

        try {

            List<String> suggestions = engine.getRecipeSuggestions();

            recipeArea.append("SMART FOOD WASTE REDUCER\n");
            recipeArea.append("RECIPE SUGGESTIONS\n");
            recipeArea.append("----------------------------------------\n\n");

            for (int i = 0; i < suggestions.size(); i++) {

                recipeArea.append(
                    (i + 1) + ". " + suggestions.get(i) + "\n\n"
                );
            }

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                this,
                "Unable to load recipes: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );

        } finally {

            engine.closeConnection();
        }
    }
}
