package com.trainreservation.ui;

import com.trainreservation.model.Reservation;
import com.trainreservation.model.ReservationStatus;
import com.trainreservation.model.User;
import com.trainreservation.service.ReservationService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Displays the logged-in user's booking history with live search and status filtering.
 */
public class BookingHistoryPanel extends JPanel {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String[] COLUMNS = {
            "PNR", "Train No", "Train Name", "Passenger", "Route",
            "Date", "Class", "Seat", "Fare", "Status", "Booked At"
    };

    private final User currentUser;
    private final ReservationService reservationService;

    private final JTextField searchField = UITheme.createTextField();
    private final JComboBox<String> statusFilterCombo = UITheme.createComboBox(
            new String[]{"All", "CONFIRMED", "CANCELLED"});
    private final JButton refreshButton = UITheme.createSecondaryButton("Refresh");
    private final JButton viewDetailsButton = UITheme.createPrimaryButton("View Selected Ticket");
    private final JLabel countLabel = new JLabel("0 bookings");

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    private List<Reservation> allBookings = List.of();
    private List<Reservation> filteredBookings = List.of();

    public BookingHistoryPanel(User currentUser, ReservationService reservationService) {
        this.currentUser = currentUser;
        this.reservationService = reservationService;
        initUI();
        refreshData();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.BG_CANVAS);

        JPanel card = UITheme.createCardPanel(20);
        card.setLayout(new BorderLayout(0, 14));

        // Top controls
        JPanel topBar = new JPanel(new BorderLayout(12, 8));
        topBar.setBackground(Color.WHITE);

        JPanel titleGroup = new JPanel(new BorderLayout());
        titleGroup.setBackground(Color.WHITE);
        JLabel title = new JLabel("My Booking History");
        title.setFont(UITheme.SECTION_FONT);
        title.setForeground(UITheme.TEXT_PRIMARY);
        countLabel.setFont(UITheme.SUBTITLE_FONT);
        countLabel.setForeground(UITheme.TEXT_SECONDARY);
        titleGroup.add(title, BorderLayout.WEST);
        titleGroup.add(countLabel, BorderLayout.EAST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filters.setBackground(Color.WHITE);
        searchField.setPreferredSize(new Dimension(240, 36));
        searchField.setToolTipText("Search by PNR, train, or passenger");
        statusFilterCombo.setPreferredSize(new Dimension(140, 36));

        filters.add(UITheme.createFieldLabel("Search: "));
        filters.add(searchField);
        filters.add(Box.createHorizontalStrut(12));
        filters.add(UITheme.createFieldLabel("Status: "));
        filters.add(statusFilterCombo);
        filters.add(Box.createHorizontalStrut(12));
        filters.add(refreshButton);
        filters.add(Box.createHorizontalStrut(10));
        filters.add(viewDetailsButton);

        topBar.add(titleGroup, BorderLayout.NORTH);
        topBar.add(filters, BorderLayout.SOUTH);

        // Table styling
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowGrid(true);
        table.setGridColor(new Color(226, 232, 240));
        table.getTableHeader().setFont(UITheme.LABEL_FONT);
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setForeground(UITheme.TEXT_PRIMARY);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Custom status color renderer
        table.getColumnModel().getColumn(9).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int col) {
                super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(UITheme.LABEL_FONT);
                String text = value == null ? "" : value.toString();
                if (!isSelected) {
                    setForeground("CONFIRMED".equals(text) ? UITheme.SUCCESS : UITheme.DANGER);
                }
                return this;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_LIGHT));

        card.add(topBar, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        // Listeners
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilters();
            }
        });
        statusFilterCombo.addActionListener(e -> applyFilters());
        refreshButton.addActionListener(e -> refreshData());
        viewDetailsButton.addActionListener(e -> showSelectedTicketDetails());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showSelectedTicketDetails();
                }
            }
        });
    }

    public void refreshData() {
        refreshButton.setEnabled(false);
        SwingWorker<List<Reservation>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Reservation> doInBackground() throws Exception {
                return reservationService.getUserBookings(currentUser.getUserId());
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    allBookings = get();
                    applyFilters();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof SQLException) {
                        UITheme.showError(BookingHistoryPanel.this, "Database Error", cause.getMessage());
                    } else {
                        UITheme.showError(BookingHistoryPanel.this, "Error Loading History", cause.getMessage());
                    }
                }
            }
        };
        worker.execute();
    }

    private void applyFilters() {
        String query = searchField.getText().trim().toLowerCase();
        String statusFilter = (String) statusFilterCombo.getSelectedItem();

        List<Reservation> matches = new ArrayList<>();
        for (Reservation r : allBookings) {
            if (statusFilter != null && !"All".equals(statusFilter)) {
                if (!r.getStatus().name().equals(statusFilter)) {
                    continue;
                }
            }
            if (!query.isEmpty()) {
                boolean hit = containsIgnoreCase(r.getPnrNumber(), query)
                        || containsIgnoreCase(r.getTrainNumber(), query)
                        || containsIgnoreCase(r.getTrainName(), query)
                        || containsIgnoreCase(r.getPassengerName(), query)
                        || containsIgnoreCase(r.getFromStation(), query)
                        || containsIgnoreCase(r.getToStation(), query);
                if (!hit) {
                    continue;
                }
            }
            matches.add(r);
        }

        this.filteredBookings = matches;
        tableModel.setRowCount(0);
        for (Reservation r : matches) {
            tableModel.addRow(new Object[]{
                    r.getPnrNumber(),
                    r.getTrainNumber(),
                    r.getTrainName(),
                    r.getPassengerName(),
                    r.getFromStation() + " -> " + r.getToStation(),
                    r.getJourneyDate(),
                    r.getClassType().getCode(),
                    r.getSeatNumber(),
                    "Rs. " + r.getFare(),
                    r.getStatus().name(),
                    r.getBookedAt() != null ? r.getBookedAt().format(TS_FORMAT) : "-"
            });
        }
        countLabel.setText(matches.size() + " booking(s)");
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    private void showSelectedTicketDetails() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= filteredBookings.size()) {
            UITheme.showWarning(this, "No Selection", "Please select a ticket row first.");
            return;
        }
        Reservation r = filteredBookings.get(row);
        String booked = r.getBookedAt() != null ? r.getBookedAt().format(TS_FORMAT) : "-";
        String cancelled = r.getCancelledAt() != null
                ? "\nCancelled At: " + r.getCancelledAt().format(TS_FORMAT)
                : "";

        String details = "PNR Number: " + r.getPnrNumber() + "\n"
                + "Status: " + r.getStatus() + "\n"
                + "Train: " + r.getTrainNumber() + " - " + r.getTrainName() + "\n"
                + "Route: " + r.getFromStation() + " -> " + r.getToStation() + "\n"
                + "Journey Date: " + r.getJourneyDate() + "\n"
                + "Class / Seat: " + r.getClassType().getDisplayName() + " / " + r.getSeatNumber() + "\n"
                + "Passenger: " + r.getPassengerName() + " (" + r.getPassengerAge()
                + ", " + r.getPassengerGender() + ")\n"
                + "Phone: " + r.getPassengerPhone() + "\n"
                + "Fare: Rs. " + r.getFare() + "\n"
                + "Booked At: " + booked
                + cancelled;

        UITheme.showInfo(this, "Ticket Details - " + r.getPnrNumber(), details);
    }
}
