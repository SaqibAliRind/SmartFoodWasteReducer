
package com.smartfoodwaste.gui;

import javax.swing.*;
import java.awt.*;

import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.User;

public class RegisterFrame extends JFrame {

    private JTextField usernameField;
    private JTextField emailField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;

    public RegisterFrame() {

        setTitle("User Registration");
        setSize(450, 420);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridLayout(6, 2, 10, 15));

        panel.setBorder(
                BorderFactory.createEmptyBorder(25, 25, 25, 25)
        );

        panel.add(new JLabel("Username:"));
        usernameField = new JTextField();
        panel.add(usernameField);

        panel.add(new JLabel("Email:"));
        emailField = new JTextField();
        panel.add(emailField);

        panel.add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        panel.add(passwordField);

        panel.add(new JLabel("Confirm Password:"));
        confirmPasswordField = new JPasswordField();
        panel.add(confirmPasswordField);

        JButton registerButton = new JButton("Register");
        JButton clearButton = new JButton("Clear");

        panel.add(registerButton);
        panel.add(clearButton);

        add(panel);

        registerButton.addActionListener(e -> registerUser());

        clearButton.addActionListener(e -> clearFields());

        setVisible(true);
    }

    // Register User
    private void registerUser() {

        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();

        String password = new String(
                passwordField.getPassword()
        );

        String confirmPassword = new String(
                confirmPasswordField.getPassword()
        );

        if (username.isEmpty()
                || email.isEmpty()
                || password.isEmpty()
                || confirmPassword.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please fill all fields!"
            );

            return;
        }

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid email address!"
            );

            return;
        }

        if (password.length() < 8) {

            JOptionPane.showMessageDialog(
                    this,
                    "Password must be at least 8 characters!"
            );

            return;
        }

        if (!password.equals(confirmPassword)) {

            JOptionPane.showMessageDialog(
                    this,
                    "Passwords do not match!"
            );

            return;
        }

        User user = new User(
                username,
                email,
                password,
                "User"
        );

        UserManager manager = null;

        try {

            manager = new UserManager();

            manager.registerUser(user);

            JOptionPane.showMessageDialog(
                    this,
                    "Registration Successful!"
            );

            clearFields();

        } catch (IllegalArgumentException ex) {

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE
            );

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + ex.getMessage(),
                    "Registration Error",
                    JOptionPane.ERROR_MESSAGE
            );

        } finally {

            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    // Clear Fields
    private void clearFields() {

        usernameField.setText("");
        emailField.setText("");
        passwordField.setText("");
        confirmPasswordField.setText("");
    }
}
