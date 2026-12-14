package com.trainreservation.ui;

import com.trainreservation.model.Reservation;
import com.trainreservation.model.ReservationStatus;
import com.trainreservation.model.User;
import com.trainreservation.service.ReservationService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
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
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/**
 * Allows the logged-in user to look up and cancel only their own tickets by PNR.
 */
public class CancelTicketPanel extends JPanel {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final User currentUser;
    private final ReservationService reservationService;
    private final Runnable onBookingChanged;

    private final JTextField pnrField = UITheme.createTextField();
    private final JButton searchButton = UITheme.createPrimaryButton("Find Ticket");
    private final JButton cancelButton = UITheme.createDangerButton("Cancel Ticket");

    private final JPanel detailsCard = UITheme.createCardPanel(22);
    private final JLabel statusBadge = new JLabel("--");
    private final JLabel pnrValueLabel = new JLabel("--");
    private final JLabel trainValueLabel = new JLabel("--");
    private final JLabel routeValueLabel = new JLabel("--");
    private final JLabel dateValueLabel = new JLabel("--");
    private final JLabel classSeatLabel = new JLabel("--");
    private final JLabel passengerValueLabel = new JLabel("--");
    private final JLabel fareValueLabel = new JLabel("--");
    private final JLabel timestampsLabel = new JLabel("--");

    private Reservation loadedReservation;

    public CancelTicketPanel(User currentUser, ReservationService reservationService, Runnable onBookingChanged) {
        this.currentUser = currentUser;
        this.reservationService = reservationService;
        this.onBookingChanged = onBookingChanged;
        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.BG_CANVAS);

        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setBackground(UITheme.BG_CANVAS);
        wrapper.setBorder(BorderFactory.createEmptyBorder(4, 4, 16, 4));

        // Search Card
        JPanel searchCard = UITheme.createCardPanel(24);
        searchCard.setLayout(new BoxLayout(searchCard, BoxLayout.Y_AXIS));
        searchCard.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Cancel Ticket by PNR");
        title.setFont(UITheme.SECTION_FONT);
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Enter your PNR number to inspect and cancel your reservation.");
        subtitle.setFont(UITheme.SUBTITLE_FONT);
        subtitle.setForeground(UITheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchRow.setBackground(Color.WHITE);
        searchRow.setAlignmentX(LEFT_ALIGNMENT);
        pnrField.setPreferredSize(new Dimension(260, 38));
        pnrField.setFont(UITheme.MONO_FONT);
        searchRow.add(pnrField);
        searchRow.add(Box.createHorizontalStrut(12));
        searchRow.add(searchButton);

        searchCard.add(title);
        searchCard.add(Box.createVerticalStrut(4));
        searchCard.add(subtitle);
        searchCard.add(Box.createVerticalStrut(14));
        searchCard.add(UITheme.createFieldLabel("PNR Number (e.g. PNR12345678)"));
        searchCard.add(Box.createVerticalStrut(6));
        searchCard.add(searchRow);

        // Details Card
        detailsCard.setLayout(new BoxLayout(detailsCard, BoxLayout.Y_AXIS));
        detailsCard.setAlignmentX(LEFT_ALIGNMENT);
        detailsCard.setVisible(false);

        JPanel headerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headerRow.setBackground(Color.WHITE);
        headerRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel detailsTitle = new JLabel("Reservation Details   ");
        detailsTitle.setFont(UITheme.SECTION_FONT);
        detailsTitle.setForeground(UITheme.TEXT_PRIMARY);
        statusBadge.setFont(UITheme.BUTTON_FONT);
        headerRow.add(detailsTitle);
        headerRow.add(statusBadge);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setBackground(Color.WHITE);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 20);

        addDetailRow(grid, gbc, 0, "PNR Number", pnrValueLabel);
        addDetailRow(grid, gbc, 1, "Train", trainValueLabel);
        addDetailRow(grid, gbc, 2, "Route", routeValueLabel);
        addDetailRow(grid, gbc, 3, "Journey Date", dateValueLabel);
        addDetailRow(grid, gbc, 4, "Class / Seat", classSeatLabel);
        addDetailRow(grid, gbc, 5, "Passenger", passengerValueLabel);
        addDetailRow(grid, gbc, 6, "Fare", fareValueLabel);
        addDetailRow(grid, gbc, 7, "Timestamps", timestampsLabel);

        cancelButton.setAlignmentX(LEFT_ALIGNMENT);

        detailsCard.add(headerRow);
        detailsCard.add(Box.createVerticalStrut(12));
        detailsCard.add(grid);
        detailsCard.add(Box.createVerticalStrut(16));
        detailsCard.add(cancelButton);

        searchButton.addActionListener(e -> handleLookup());
        pnrField.addActionListener(e -> handleLookup());
        cancelButton.addActionListener(e -> handleCancel());

        wrapper.add(searchCard);
        wrapper.add(Box.createVerticalStrut(16));
        wrapper.add(detailsCard);
        add(wrapper, BorderLayout.NORTH);
    }

    private void addDetailRow(JPanel grid, GridBagConstraints gbc, int row, String label, JLabel valueLabel) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.25;
        JLabel key = UITheme.createFieldLabel(label + ":");
        grid.add(key, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.75;
        valueLabel.setFont(UITheme.INPUT_FONT);
        valueLabel.setForeground(UITheme.TEXT_PRIMARY);
        grid.add(valueLabel, gbc);
    }

    private void handleLookup() {
        String pnr = pnrField.getText();
        searchButton.setEnabled(false);
        searchButton.setText("Searching...");

        SwingWorker<Optional<Reservation>, Void> worker = new SwingWorker<>() {
            @Override
            protected Optional<Reservation> doInBackground() throws Exception {
                return reservationService.getTicketByPnrForUser(pnr, currentUser.getUserId());
            }

            @Override
            protected void done() {
                searchButton.setEnabled(true);
                searchButton.setText("Find Ticket");
                try {
                    Optional<Reservation> result = get();
                    if (result.isEmpty()) {
                        loadedReservation = null;
                        detailsCard.setVisible(false);
                        UITheme.showWarning(CancelTicketPanel.this, "Ticket Not Found",
                                "No ticket found with that PNR under your account.");
                        return;
                    }
                    displayReservation(result.get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof IllegalArgumentException) {
                        UITheme.showWarning(CancelTicketPanel.this, "Invalid PNR", cause.getMessage());
                    } else if (cause instanceof SQLException) {
                        UITheme.showError(CancelTicketPanel.this, "Database Error", cause.getMessage());
                    } else {
                        UITheme.showError(CancelTicketPanel.this, "Lookup Failed", cause.getMessage());
                    }
                }
            }
        };
        worker.execute();
    }

    private void displayReservation(Reservation res) {
        this.loadedReservation = res;
        pnrValueLabel.setText(res.getPnrNumber());
        trainValueLabel.setText(res.getTrainNumber() + " - " + res.getTrainName());
        routeValueLabel.setText(res.getFromStation() + " -> " + res.getToStation());
        dateValueLabel.setText(res.getJourneyDate().toString());
        classSeatLabel.setText(res.getClassType().getDisplayName() + " | Seat " + res.getSeatNumber());
        passengerValueLabel.setText(res.getPassengerName() + " (" + res.getPassengerAge()
                + ", " + res.getPassengerGender() + ", " + res.getPassengerPhone() + ")");
        fareValueLabel.setText("Rs. " + res.getFare());

        String booked = res.getBookedAt() != null ? res.getBookedAt().format(TS_FORMAT) : "-";
        String cancelled = res.getCancelledAt() != null ? " | Cancelled: " + res.getCancelledAt().format(TS_FORMAT) : "";
        timestampsLabel.setText("Booked: " + booked + cancelled);

        boolean confirmed = res.getStatus() == ReservationStatus.CONFIRMED;
        statusBadge.setText("[" + res.getStatus().name() + "]");
        statusBadge.setForeground(confirmed ? UITheme.SUCCESS : UITheme.DANGER);

        cancelButton.setEnabled(confirmed);
        cancelButton.setText(confirmed ? "Cancel Ticket" : "Already Cancelled");
        detailsCard.setVisible(true);
        revalidate();
        repaint();
    }

    private void handleCancel() {
        if (loadedReservation == null || loadedReservation.getStatus() != ReservationStatus.CONFIRMED) {
            return;
        }

        String prompt = "Are you sure you want to cancel this ticket?\n\n"
                + "PNR: " + loadedReservation.getPnrNumber() + "\n"
                + "Train: " + loadedReservation.getTrainNumber() + " - " + loadedReservation.getTrainName() + "\n"
                + "Passenger: " + loadedReservation.getPassengerName() + "\n"
                + "Journey Date: " + loadedReservation.getJourneyDate();

        if (!UITheme.showConfirm(this, "Confirm Ticket Cancellation", prompt)) {
            return;
        }

        cancelButton.setEnabled(false);
        cancelButton.setText("Cancelling...");

        String pnrToCancel = loadedReservation.getPnrNumber();
        SwingWorker<Reservation, Void> worker = new SwingWorker<>() {
            @Override
            protected Reservation doInBackground() throws Exception {
                return reservationService.cancelTicket(pnrToCancel, currentUser.getUserId());
            }

            @Override
            protected void done() {
                try {
                    Reservation updated = get();
                    displayReservation(updated);
                    UITheme.showInfo(CancelTicketPanel.this, "Ticket Cancelled",
                            "Ticket " + updated.getPnrNumber() + " has been cancelled.");
                    if (onBookingChanged != null) {
                        onBookingChanged.run();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    cancelButton.setEnabled(true);
                    cancelButton.setText("Cancel Ticket");
                    Throwable cause = ex.getCause();
                    if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException) {
                        UITheme.showWarning(CancelTicketPanel.this, "Cancellation Failed", cause.getMessage());
                    } else if (cause instanceof SQLException) {
                        UITheme.showError(CancelTicketPanel.this, "Database Error", cause.getMessage());
                    } else {
                        UITheme.showError(CancelTicketPanel.this, "Error", cause.getMessage());
                    }
                }
            }
        };
        worker.execute();
    }
}
