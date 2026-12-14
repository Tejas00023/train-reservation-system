package com.trainreservation.ui;

import com.trainreservation.model.User;
import com.trainreservation.service.AuthService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

/**
 * Registration window for creating a new passenger account.
 */
public class RegisterFrame extends JFrame {

    private final AuthService authService;

    private final JTextField fullNameField = UITheme.createTextField();
    private final JTextField usernameField = UITheme.createTextField();
    private final JTextField emailField = UITheme.createTextField();
    private final JTextField phoneField = UITheme.createTextField();
    private final JPasswordField passwordField = UITheme.createPasswordField();
    private final JPasswordField confirmPasswordField = UITheme.createPasswordField();
    private final JCheckBox showPasswordCheck = new JCheckBox("Show passwords");
    private final JButton registerButton = UITheme.createPrimaryButton("Create Account");
    private final JButton backButton = UITheme.createSecondaryButton("Back to Login");

    public RegisterFrame() {
        this.authService = new AuthService();
        initUI();
    }

    private void initUI() {
        setTitle("Train Reservation System - Create Account");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(540, 650));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UITheme.BG_CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel card = UITheme.createCardPanel(28);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(460, 560));

        JLabel titleLabel = new JLabel("Create Your Account");
        titleLabel.setFont(UITheme.TITLE_FONT);
        titleLabel.setForeground(UITheme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Register once to book trains, view PNRs, and manage trips.");
        subtitleLabel.setFont(UITheme.SUBTITLE_FONT);
        subtitleLabel.setForeground(UITheme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitleLabel);
        card.add(Box.createVerticalStrut(18));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;
        gbc.insets = new Insets(0, 0, 4, 0);

        int row = 0;
        row = addFormRow(form, gbc, row, "Full Name", fullNameField);
        row = addFormRow(form, gbc, row, "Username (3-30 letters, numbers, _)", usernameField);
        row = addFormRow(form, gbc, row, "Email Address", emailField);
        row = addFormRow(form, gbc, row, "Phone Number (10-14 digits)", phoneField);
        row = addFormRow(form, gbc, row, "Password (min 6 chars, letter + number)", passwordField);
        addFormRow(form, gbc, row, "Confirm Password", confirmPasswordField);

        card.add(form);

        showPasswordCheck.setBackground(Color.WHITE);
        showPasswordCheck.setFont(UITheme.SUBTITLE_FONT);
        showPasswordCheck.setForeground(UITheme.TEXT_SECONDARY);
        showPasswordCheck.setAlignmentX(LEFT_ALIGNMENT);
        char defaultEcho = passwordField.getEchoChar();
        showPasswordCheck.addActionListener(e -> {
            char echo = showPasswordCheck.isSelected() ? (char) 0 : defaultEcho;
            passwordField.setEchoChar(echo);
            confirmPasswordField.setEchoChar(echo);
        });
        card.add(showPasswordCheck);
        card.add(Box.createVerticalStrut(16));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setBackground(Color.WHITE);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.add(backButton);
        actions.add(registerButton);
        card.add(actions);

        registerButton.addActionListener(e -> handleRegister());
        backButton.addActionListener(e -> openLogin(null));
        getRootPane().setDefaultButton(registerButton);

        root.add(card);
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    private int addFormRow(JPanel form, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridy = row++;
        gbc.insets = new Insets(4, 0, 2, 0);
        form.add(UITheme.createFieldLabel(labelText), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        form.add(field, gbc);
        return row;
    }

    private void handleRegister() {
        String fullName = fullNameField.getText();
        String username = usernameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmPasswordField.getPassword());

        setFormBusy(true);

        SwingWorker<User, Void> worker = new SwingWorker<>() {
            @Override
            protected User doInBackground() throws Exception {
                return authService.register(fullName, username, email, phone, password, confirm);
            }

            @Override
            protected void done() {
                setFormBusy(false);
                try {
                    User created = get();
                    UITheme.showInfo(RegisterFrame.this, "Registration Successful",
                            "Account created for " + created.getFullName() + ". Please sign in.");
                    openLogin(created.getUsername());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof IllegalArgumentException) {
                        UITheme.showWarning(RegisterFrame.this, "Invalid Input", cause.getMessage());
                    } else if (cause instanceof SQLException) {
                        UITheme.showError(RegisterFrame.this, "Database Connection Error",
                                "Could not reach MySQL to save your account.\n"
                              + "Verify MySQL 8.4 is running and config/db.properties is correct.\n\n"
                              + "Details: " + cause.getMessage());
                    } else {
                        UITheme.showError(RegisterFrame.this, "Registration Failed", cause.getMessage());
                    }
                }
            }
        };
        worker.execute();
    }

    private void setFormBusy(boolean busy) {
        registerButton.setEnabled(!busy);
        backButton.setEnabled(!busy);
        registerButton.setText(busy ? "Creating..." : "Create Account");
    }

    private void openLogin(String prefillUsername) {
        new LoginFrame(prefillUsername).setVisible(true);
        dispose();
    }
}
