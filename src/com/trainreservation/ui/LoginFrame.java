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
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

/**
 * Login screen with modern split layout.
 */
public class LoginFrame extends JFrame {

    private final AuthService authService;

    private final JTextField usernameField = UITheme.createTextField();
    private final JPasswordField passwordField = UITheme.createPasswordField();
    private final JCheckBox showPasswordCheck = new JCheckBox("Show password");
    private final JButton loginButton = UITheme.createPrimaryButton("Sign In");
    private final JButton registerButton = UITheme.createSecondaryButton("Create Account");

    public LoginFrame() {
        this(null);
    }

    public LoginFrame(String prefillUsername) {
        this.authService = new AuthService();
        initUI();
        if (prefillUsername != null && !prefillUsername.isBlank()) {
            usernameField.setText(prefillUsername);
            passwordField.requestFocusInWindow();
        }
    }

    private void initUI() {
        setTitle("Train Reservation System - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(780, 480));
        setLocationRelativeTo(null);

        JPanel container = new JPanel(new GridLayout(1, 2));

        // Left branding panel
        JPanel brandPanel = new JPanel();
        brandPanel.setBackground(UITheme.BG_SIDEBAR);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(BorderFactory.createEmptyBorder(44, 36, 44, 36));

        JLabel appBadge = new JLabel("RAILWAY RESERVATION");
        appBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        appBadge.setForeground(new Color(96, 165, 250));
        appBadge.setAlignmentX(LEFT_ALIGNMENT);

        JLabel brandTitle = new JLabel("<html>Train Ticket<br/>Booking Portal</html>");
        brandTitle.setFont(new Font("Segoe UI", Font.BOLD, 28));
        brandTitle.setForeground(Color.WHITE);
        brandTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel brandDesc = new JLabel(
                "<html>Fast, secure seat booking with instant PNR generation, "
              + "auto train lookup, and complete trip history.</html>");
        brandDesc.setFont(UITheme.SUBTITLE_FONT);
        brandDesc.setForeground(new Color(203, 213, 225));
        brandDesc.setAlignmentX(LEFT_ALIGNMENT);

        brandPanel.add(appBadge);
        brandPanel.add(Box.createVerticalStrut(12));
        brandPanel.add(brandTitle);
        brandPanel.add(Box.createVerticalStrut(16));
        brandPanel.add(brandDesc);
        brandPanel.add(Box.createVerticalStrut(28));
        brandPanel.add(createFeatureBullet("Auto train name & fare from train number"));
        brandPanel.add(Box.createVerticalStrut(10));
        brandPanel.add(createFeatureBullet("Unique PNR & conflict-free seat allocation"));
        brandPanel.add(Box.createVerticalStrut(10));
        brandPanel.add(createFeatureBullet("Cancel tickets by PNR & track history"));

        // Right login form panel
        JPanel rightWrapper = new JPanel(new BorderLayout());
        rightWrapper.setBackground(Color.WHITE);
        rightWrapper.setBorder(BorderFactory.createEmptyBorder(44, 40, 44, 40));

        JPanel formPanel = new JPanel();
        formPanel.setBackground(Color.WHITE);
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Welcome Back");
        heading.setFont(UITheme.TITLE_FONT);
        heading.setForeground(UITheme.TEXT_PRIMARY);
        heading.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subheading = new JLabel("Sign in with your account credentials.");
        subheading.setFont(UITheme.SUBTITLE_FONT);
        subheading.setForeground(UITheme.TEXT_SECONDARY);
        subheading.setAlignmentX(LEFT_ALIGNMENT);

        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        usernameField.setAlignmentX(LEFT_ALIGNMENT);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setAlignmentX(LEFT_ALIGNMENT);

        showPasswordCheck.setBackground(Color.WHITE);
        showPasswordCheck.setFont(UITheme.SUBTITLE_FONT);
        showPasswordCheck.setForeground(UITheme.TEXT_SECONDARY);
        showPasswordCheck.setAlignmentX(LEFT_ALIGNMENT);
        char defaultEcho = passwordField.getEchoChar();
        showPasswordCheck.addActionListener(e ->
                passwordField.setEchoChar(showPasswordCheck.isSelected() ? (char) 0 : defaultEcho));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.setBackground(Color.WHITE);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.add(loginButton);
        buttons.add(Box.createHorizontalStrut(12));
        buttons.add(registerButton);

        formPanel.add(heading);
        formPanel.add(Box.createVerticalStrut(4));
        formPanel.add(subheading);
        formPanel.add(Box.createVerticalStrut(26));
        formPanel.add(UITheme.createFieldLabel("Username"));
        formPanel.add(Box.createVerticalStrut(6));
        formPanel.add(usernameField);
        formPanel.add(Box.createVerticalStrut(14));
        formPanel.add(UITheme.createFieldLabel("Password"));
        formPanel.add(Box.createVerticalStrut(6));
        formPanel.add(passwordField);
        formPanel.add(Box.createVerticalStrut(8));
        formPanel.add(showPasswordCheck);
        formPanel.add(Box.createVerticalStrut(22));
        formPanel.add(buttons);

        rightWrapper.add(formPanel, BorderLayout.CENTER);

        loginButton.addActionListener(e -> handleLogin());
        registerButton.addActionListener(e -> {
            new RegisterFrame().setVisible(true);
            dispose();
        });
        getRootPane().setDefaultButton(loginButton);

        container.add(brandPanel);
        container.add(rightWrapper);
        setContentPane(container);
        pack();
        setLocationRelativeTo(null);
    }

    private JLabel createFeatureBullet(String text) {
        JLabel label = new JLabel("•  " + text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(new Color(226, 232, 240));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private void handleLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        setFormBusy(true);

        SwingWorker<User, Void> worker = new SwingWorker<>() {
            @Override
            protected User doInBackground() throws Exception {
                return authService.login(username, password);
            }

            @Override
            protected void done() {
                setFormBusy(false);
                try {
                    User user = get();
                    openPostLoginView(user);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof IllegalArgumentException) {
                        UITheme.showWarning(LoginFrame.this, "Login Failed", cause.getMessage());
                    } else if (cause instanceof SQLException) {
                        UITheme.showError(LoginFrame.this, "Database Connection Error",
                                "Cannot connect to MySQL (`train_reservation` on localhost:3306).\n"
                              + "Please check that MySQL 8.4 is running and config/db.properties is valid.\n\n"
                              + "Details: " + cause.getMessage());
                    } else {
                        UITheme.showError(LoginFrame.this, "Unexpected Error", cause.getMessage());
                    }
                }
            }
        };
        worker.execute();
    }

    private void setFormBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        registerButton.setEnabled(!busy);
        loginButton.setText(busy ? "Signing in..." : "Sign In");
    }

    private void openPostLoginView(User user) {
        new DashboardFrame(user).setVisible(true);
        dispose();
    }
}
