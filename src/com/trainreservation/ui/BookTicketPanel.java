package com.trainreservation.ui;

import com.trainreservation.model.ClassType;
import com.trainreservation.model.Reservation;
import com.trainreservation.model.Train;
import com.trainreservation.model.User;
import com.trainreservation.service.ReservationService;
import com.trainreservation.service.TrainService;
import com.trainreservation.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/**
 * Ticket booking panel with live auto train-name lookup, date validation, and PNR receipt.
 */
public class BookTicketPanel extends JPanel {

    private final User currentUser;
    private final TrainService trainService;
    private final ReservationService reservationService;
    private final Runnable onBookingChanged;

    private final JComboBox<Train> quickTrainCombo = new JComboBox<>();
    private final JTextField trainNumberField = UITheme.createTextField();
    private final JTextField trainNameField = UITheme.createTextField();
    private final JLabel trainStatusLabel = new JLabel("Enter a train number (e.g. 12301) to auto-fill details.");
    private final JTextField fromStationField = UITheme.createTextField();
    private final JTextField toStationField = UITheme.createTextField();
    private final JComboBox<ClassType> classTypeCombo = UITheme.createComboBox(ClassType.values());
    private final JTextField journeyDateField = UITheme.createTextField();
    private final JLabel farePreviewLabel = new JLabel("Estimated Fare: --");

    private final JTextField passengerNameField = UITheme.createTextField();
    private final JTextField passengerAgeField = UITheme.createTextField();
    private final JComboBox<String> genderCombo = UITheme.createComboBox(new String[]{"Male", "Female", "Other"});
    private final JTextField passengerPhoneField = UITheme.createTextField();

    private final JButton bookButton = UITheme.createSuccessButton("Confirm & Book Ticket");
    private final JButton clearButton = UITheme.createSecondaryButton("Clear Form");
    private final JLabel lastPnrBanner = new JLabel(" ");

    private final Timer lookupTimer;
    private Train matchedTrain;
    private boolean suppressComboEvent = false;

    public BookTicketPanel(User currentUser, TrainService trainService,
                           ReservationService reservationService, Runnable onBookingChanged) {
        this.currentUser = currentUser;
        this.trainService = trainService;
        this.reservationService = reservationService;
        this.onBookingChanged = onBookingChanged;
        this.lookupTimer = new Timer(250, e -> performTrainLookup());
        this.lookupTimer.setRepeats(false);

        initUI();
        loadTrainList();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.BG_CANVAS);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UITheme.BG_CANVAS);
        content.setBorder(BorderFactory.createEmptyBorder(4, 4, 16, 4));

        JPanel card = UITheme.createCardPanel(24);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Book a Train Ticket");
        title.setFont(UITheme.SECTION_FONT);
        title.setForeground(UITheme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Type a train number or pick from the list to auto-fill train name, route, and fare.");
        subtitle.setFont(UITheme.SUBTITLE_FONT);
        subtitle.setForeground(UITheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(18));

        // Configure read-only train name field and combo renderer
        trainNameField.setEditable(false);
        trainNameField.setBackground(new Color(241, 245, 249));
        journeyDateField.setText(LocalDate.now().toString());
        passengerNameField.setText(currentUser.getFullName());
        passengerPhoneField.setText(currentUser.getPhone());

        quickTrainCombo.setFont(UITheme.INPUT_FONT);
        quickTrainCombo.setBackground(Color.WHITE);
        quickTrainCombo.setPreferredSize(new Dimension(280, 38));
        quickTrainCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value == null) {
                    setText("-- Quick Select Train (optional) --");
                } else if (value instanceof Train t) {
                    setText(t.getTrainNumber() + " - " + t.getTrainName());
                }
                return this;
            }
        });
        quickTrainCombo.addActionListener(e -> {
            if (suppressComboEvent) {
                return;
            }
            Object selected = quickTrainCombo.getSelectedItem();
            if (selected instanceof Train t) {
                trainNumberField.setText(t.getTrainNumber());
            }
        });

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 0, 4, 16);
        gbc.weightx = 0.5;

        // Row 0: Quick select train (spans 2 columns)
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        form.add(UITheme.createFieldLabel("Quick Select Train (Optional)"), gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(quickTrainCombo, gbc);

        // Row 2-3: Train Number + Train Name (auto-filled)
        gbc.gridwidth = 1;
        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 0, 2, 16);
        form.add(UITheme.createFieldLabel("Train Number *"), gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(4, 0, 2, 0);
        form.add(UITheme.createFieldLabel("Train Name (Auto-filled)"), gbc);

        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.insets = new Insets(0, 0, 4, 16);
        form.add(trainNumberField, gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 4, 0);
        form.add(trainNameField, gbc);

        // Row 4: Train lookup status
        gbc.gridy = 4;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 12, 0);
        trainStatusLabel.setFont(UITheme.SUBTITLE_FONT);
        trainStatusLabel.setForeground(UITheme.TEXT_MUTED);
        form.add(trainStatusLabel, gbc);

        // Row 5-6: From + To Station
        gbc.gridwidth = 1;
        gbc.gridy = 5;
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 0, 2, 16);
        form.add(UITheme.createFieldLabel("From Station *"), gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(4, 0, 2, 0);
        form.add(UITheme.createFieldLabel("To Station *"), gbc);

        gbc.gridy = 6;
        gbc.gridx = 0;
        gbc.insets = new Insets(0, 0, 12, 16);
        form.add(fromStationField, gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(toStationField, gbc);

        // Row 7-8: Journey Date + Class Type
        gbc.gridy = 7;
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 0, 2, 16);
        form.add(UITheme.createFieldLabel("Journey Date (YYYY-MM-DD, today or future) *"), gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(4, 0, 2, 0);
        form.add(UITheme.createFieldLabel("Travel Class *"), gbc);

        gbc.gridy = 8;
        gbc.gridx = 0;
        gbc.insets = new Insets(0, 0, 12, 16);
        form.add(journeyDateField, gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(classTypeCombo, gbc);

        // Row 9-10: Passenger Name + Age
        gbc.gridy = 9;
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 0, 2, 16);
        form.add(UITheme.createFieldLabel("Passenger Full Name *"), gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(4, 0, 2, 0);
        form.add(UITheme.createFieldLabel("Passenger Age (1-120) *"), gbc);

        gbc.gridy = 10;
        gbc.gridx = 0;
        gbc.insets = new Insets(0, 0, 12, 16);
        form.add(passengerNameField, gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(passengerAgeField, gbc);

        // Row 11-12: Gender + Phone
        gbc.gridy = 11;
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 0, 2, 16);
        form.add(UITheme.createFieldLabel("Gender *"), gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(4, 0, 2, 0);
        form.add(UITheme.createFieldLabel("Passenger Phone *"), gbc);

        gbc.gridy = 12;
        gbc.gridx = 0;
        gbc.insets = new Insets(0, 0, 12, 16);
        form.add(genderCombo, gbc);
        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        form.add(passengerPhoneField, gbc);

        card.add(form);
        card.add(Box.createVerticalStrut(6));

        farePreviewLabel.setFont(UITheme.SECTION_FONT);
        farePreviewLabel.setForeground(UITheme.PRIMARY);
        farePreviewLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(farePreviewLabel);
        card.add(Box.createVerticalStrut(14));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setBackground(Color.WHITE);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.add(bookButton);
        actions.add(Box.createHorizontalStrut(12));
        actions.add(clearButton);
        card.add(actions);

        card.add(Box.createVerticalStrut(14));
        lastPnrBanner.setFont(UITheme.MONO_FONT);
        lastPnrBanner.setForeground(UITheme.SUCCESS);
        lastPnrBanner.setAlignmentX(LEFT_ALIGNMENT);
        card.add(lastPnrBanner);

        // Listeners
        trainNumberField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                lookupTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                lookupTimer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                lookupTimer.restart();
            }
        });
        classTypeCombo.addActionListener(e -> updateFarePreview());
        bookButton.addActionListener(e -> handleBookTicket());
        clearButton.addActionListener(e -> resetForm());

        content.add(card);
        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(UITheme.BG_CANVAS);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void loadTrainList() {
        SwingWorker<List<Train>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Train> doInBackground() throws Exception {
                return trainService.getAllTrains();
            }

            @Override
            protected void done() {
                try {
                    List<Train> trains = get();
                    suppressComboEvent = true;
                    quickTrainCombo.removeAllItems();
                    quickTrainCombo.addItem(null);
                    for (Train t : trains) {
                        quickTrainCombo.addItem(t);
                    }
                    suppressComboEvent = false;
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private void performTrainLookup() {
        String input = trainNumberField.getText().trim().toUpperCase();
        if (input.length() < 4) {
            applyMatchedTrain(null, input.isEmpty()
                    ? "Enter a train number (e.g. 12301) to auto-fill details."
                    : "Keep typing train number...");
            return;
        }

        SwingWorker<Optional<Train>, Void> worker = new SwingWorker<>() {
            @Override
            protected Optional<Train> doInBackground() throws Exception {
                return trainService.lookupQuietly(input);
            }

            @Override
            protected void done() {
                // Ignore stale lookup if user typed something newer
                if (!trainNumberField.getText().trim().equalsIgnoreCase(input)) {
                    return;
                }
                try {
                    Optional<Train> result = get();
                    if (result.isPresent()) {
                        applyMatchedTrain(result.get(), null);
                    } else {
                        applyMatchedTrain(null, "No train found with number '" + input + "'.");
                    }
                } catch (Exception ex) {
                    applyMatchedTrain(null, "Unable to look up train right now.");
                }
            }
        };
        worker.execute();
    }

    private void applyMatchedTrain(Train train, String emptyMessage) {
        this.matchedTrain = train;
        if (train != null) {
            trainNameField.setText(train.getTrainName());
            fromStationField.setText(train.getSourceStation());
            toStationField.setText(train.getDestinationStation());
            trainStatusLabel.setText("Train found: " + train.getTrainName()
                    + " (" + train.getDepartureTime() + " -> " + train.getArrivalTime()
                    + ", Total Seats: " + train.getTotalSeats() + ")");
            trainStatusLabel.setForeground(UITheme.SUCCESS);
        } else {
            trainNameField.setText("");
            trainStatusLabel.setText(emptyMessage);
            trainStatusLabel.setForeground(
                    emptyMessage != null && emptyMessage.startsWith("No train")
                            ? UITheme.DANGER
                            : UITheme.TEXT_MUTED);
        }
        updateFarePreview();
    }

    private void updateFarePreview() {
        ClassType selectedClass = (ClassType) classTypeCombo.getSelectedItem();
        if (matchedTrain != null && selectedClass != null) {
            BigDecimal fare = matchedTrain.calculateFare(selectedClass);
            farePreviewLabel.setText("Estimated Fare (" + selectedClass.getCode() + "): Rs. " + fare);
        } else {
            farePreviewLabel.setText("Estimated Fare: --");
        }
    }

    private void handleBookTicket() {
        LocalDate journeyDate;
        try {
            journeyDate = ValidationUtil.parseAndValidateJourneyDate(journeyDateField.getText());
        } catch (IllegalArgumentException ex) {
            UITheme.showWarning(this, "Invalid Journey Date", ex.getMessage());
            return;
        }

        String trainNo = trainNumberField.getText();
        String pName = passengerNameField.getText();
        String pAge = passengerAgeField.getText();
        String pGender = (String) genderCombo.getSelectedItem();
        String pPhone = passengerPhoneField.getText();
        ClassType classType = (ClassType) classTypeCombo.getSelectedItem();
        String from = fromStationField.getText();
        String to = toStationField.getText();

        setBusy(true);

        SwingWorker<Reservation, Void> worker = new SwingWorker<>() {
            @Override
            protected Reservation doInBackground() throws Exception {
                return reservationService.bookTicket(
                        currentUser.getUserId(), trainNo, pName, pAge, pGender, pPhone,
                        classType, journeyDate, from, to);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    Reservation booked = get();
                    lastPnrBanner.setText("Last Booked PNR: " + booked.getPnrNumber()
                            + "  |  Seat: " + booked.getSeatNumber()
                            + "  |  Status: " + booked.getStatus());

                    String receipt = "Ticket Booked Successfully!\n\n"
                            + "PNR Number: " + booked.getPnrNumber() + "\n"
                            + "Train: " + booked.getTrainNumber() + " - " + booked.getTrainName() + "\n"
                            + "Route: " + booked.getFromStation() + " -> " + booked.getToStation() + "\n"
                            + "Journey Date: " + booked.getJourneyDate() + "\n"
                            + "Class / Seat: " + booked.getClassType().getCode() + " / " + booked.getSeatNumber() + "\n"
                            + "Passenger: " + booked.getPassengerName() + " (" + booked.getPassengerAge() + ", "
                            + booked.getPassengerGender() + ")\n"
                            + "Fare Paid: Rs. " + booked.getFare();

                    UITheme.showInfo(BookTicketPanel.this, "Booking Confirmed - " + booked.getPnrNumber(), receipt);
                    if (onBookingChanged != null) {
                        onBookingChanged.run();
                    }
                    resetPassengerOnly();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException) {
                        UITheme.showWarning(BookTicketPanel.this, "Cannot Book Ticket", cause.getMessage());
                    } else if (cause instanceof SQLException) {
                        UITheme.showError(BookTicketPanel.this, "Database Error",
                                "Failed to save booking in MySQL.\n\nDetails: " + cause.getMessage());
                    } else {
                        UITheme.showError(BookTicketPanel.this, "Booking Failed", cause.getMessage());
                    }
                }
            }
        };
        worker.execute();
    }

    private void setBusy(boolean busy) {
        bookButton.setEnabled(!busy);
        clearButton.setEnabled(!busy);
        bookButton.setText(busy ? "Booking..." : "Confirm & Book Ticket");
    }

    private void resetPassengerOnly() {
        passengerAgeField.setText("");
    }

    private void resetForm() {
        suppressComboEvent = true;
        quickTrainCombo.setSelectedIndex(0);
        suppressComboEvent = false;
        trainNumberField.setText("");
        trainNameField.setText("");
        fromStationField.setText("");
        toStationField.setText("");
        journeyDateField.setText(LocalDate.now().toString());
        classTypeCombo.setSelectedIndex(0);
        passengerNameField.setText(currentUser.getFullName());
        passengerAgeField.setText("");
        genderCombo.setSelectedIndex(0);
        passengerPhoneField.setText(currentUser.getPhone());
        applyMatchedTrain(null, "Enter a train number (e.g. 12301) to auto-fill details.");
    }
}
