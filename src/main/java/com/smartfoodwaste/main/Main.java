
package com.smartfoodwaste.main;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.smartfoodwaste.gui.LoginFrame;

public class Main {

    public static void main(String[] args) {

        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception e) {
            System.out.println("Theme loading failed!");
        }

        SwingUtilities.invokeLater(() -> {
            new LoginFrame();
        });
    }
}
