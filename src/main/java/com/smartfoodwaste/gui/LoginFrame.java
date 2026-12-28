
package com.smartfoodwaste.gui;

import javax.swing.*;
import java.awt.*;

import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.main.UserSession;

public class LoginFrame extends JFrame {

    private JTextField usernameField;
    private JPasswordField passwordField;

    public LoginFrame() {

        setTitle("Smart Food Waste Reducer - Login");
        setSize(450, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 15));

        panel.setBorder(
                BorderFactory.createEmptyBorder(30, 25, 30, 25)
        );

        panel.add(new JLabel("Username or Email:"));

        usernameField = new JTextField();
        panel.add(usernameField);

        panel.add(new JLabel("Password:"));

        passwordField = new JPasswordField();
        panel.add(passwordField);

        JButton loginButton = new JButton("Login");
        JButton registerButton = new JButton("Register");

        panel.add(loginButton);
        panel.add(registerButton);

        add(panel);

        loginButton.addActionListener(e -> loginUser());

        registerButton.addActionListener(e -> {
            new RegisterFrame();
        });

        setVisible(true);
    }

    // Login User
    private void loginUser() {

        String usernameOrEmail = usernameField.getText().trim();

        String password = new String(
                passwordField.getPassword()
        );

        if (usernameOrEmail.isEmpty() || password.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter username/email and password!"
            );

            return;
        }

        UserManager manager = null;

        try {

            manager = new UserManager();

            User user = manager.loginUser(
                    usernameOrEmail,
                    password
            );

            if (user == null) {

                JOptionPane.showMessageDialog(
                        this,
                        "Invalid username/email or password!",
                        "Login Failed",
                        JOptionPane.ERROR_MESSAGE
                );

                return;
            }

            // Save Logged-in User
            UserSession.setCurrentUser(user);

            JOptionPane.showMessageDialog(
                    this,
                    "Welcome " + user.getUsername()
                    + "\nRole: " + user.getRole()
            );

            dispose();

            new DashboardFrame();

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Login Error: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );

        } finally {

            if (manager != null) {
                manager.closeConnection();
            }
        }
    }
}
