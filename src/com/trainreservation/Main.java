package com.trainreservation;

import com.trainreservation.config.DatabaseConfig;
import com.trainreservation.config.DatabaseConnection;
import com.trainreservation.ui.LoginFrame;
import com.trainreservation.ui.UITheme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Application entry point. Checks MySQL connectivity and opens the Login screen.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        UITheme.applyBaseLookAndFeel();

        SwingUtilities.invokeLater(() -> {
            if (!ensureDatabaseReachable()) {
                return;
            }
            new LoginFrame().setVisible(true);
        });
    }

    private static boolean ensureDatabaseReachable() {
        while (true) {
            try {
                DatabaseConnection.reloadConfig();
                DatabaseConfig.load();
                DriverManager.setLoginTimeout(4);
                try (Connection conn = DatabaseConnection.getConnection()) {
                    if (conn != null && conn.isValid(3)) {
                        return true;
                    }
                }
            } catch (IllegalStateException ex) {
                int choice = showRetryDialog(
                        "Configuration Error:\n" + ex.getMessage()
                      + "\n\nPlease check config/db.properties and click Retry.");
                if (choice != 0) {
                    return false;
                }
                continue;
            } catch (SQLException ex) {
                int choice = showRetryDialog(
                        "Could not connect to MySQL (train_reservation on localhost:3306).\n\n"
                      + "Please verify:\n"
                      + "1. MySQL 8.4 Server is running.\n"
                      + "2. mysql-connector-j-*.jar is inside the lib/ folder.\n"
                      + "3. Your password in config/db.properties is correct.\n\n"
                      + "Details: " + ex.getMessage());
                if (choice != 0) {
                    return false;
                }
                continue;
            }

            int choice = showRetryDialog("Database connection check failed. Click Retry or Exit.");
            if (choice != 0) {
                return false;
            }
        }
    }

    private static int showRetryDialog(String message) {
        Object[] options = {"Retry", "Exit"};
        return JOptionPane.showOptionDialog(
                null,
                message,
                "MySQL Connection Unreachable",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.ERROR_MESSAGE,
                null,
                options,
                options[0]);
    }
}
