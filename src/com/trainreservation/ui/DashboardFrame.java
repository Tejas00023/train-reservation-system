package com.trainreservation.ui;

import com.trainreservation.model.Reservation;
import com.trainreservation.model.ReservationStatus;
import com.trainreservation.model.Train;
import com.trainreservation.model.User;
import com.trainreservation.service.ReservationService;
import com.trainreservation.service.TrainService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Modern main dashboard with sidebar navigation, live stats, and feature panels.
 */
public class DashboardFrame extends JFrame {

    private static final String CARD_OVERVIEW = "OVERVIEW";
    private static final String CARD_BOOK = "BOOK";
    private static final String CARD_CANCEL = "CANCEL";
    private static final String CARD_HISTORY = "HISTORY";

    private final User currentUser;
    private final TrainService trainService = new TrainService();
    private final ReservationService reservationService = new ReservationService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final JLabel headerTitleLabel = new JLabel("Dashboard Overview");
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final JLabel totalBookingsValue = new JLabel("0");
    private final JLabel confirmedValue = new JLabel("0");
    private final JLabel cancelledValue = new JLabel("0");
    private final JLabel trainsCountValue = new JLabel("0");

    private final DefaultTableModel trainsTableModel = new DefaultTableModel(
            new String[]{"Train No", "Train Name", "Source", "Destination", "Departure", "Arrival", "Base Fare", "Total Seats"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private BookTicketPanel bookTicketPanel;
    private CancelTicketPanel cancelTicketPanel;
    private BookingHistoryPanel bookingHistoryPanel;

    public DashboardFrame(User currentUser) {
        this.currentUser = currentUser;
        initUI();
        refreshOverviewData();
        switchCard(CARD_OVERVIEW, "Dashboard Overview");
    }

    private void initUI() {
        setTitle("Train Reservation System - Dashboard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_CANVAS);

        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(UITheme.BG_CANVAS);
        mainArea.add(buildHeader(), BorderLayout.NORTH);

        Runnable onDataChanged = () -> {
            refreshOverviewData();
            if (bookingHistoryPanel != null) {
                bookingHistoryPanel.refreshData();
            }
        };

        bookTicketPanel = new BookTicketPanel(currentUser, trainService, reservationService, onDataChanged);
        cancelTicketPanel = new CancelTicketPanel(currentUser, reservationService, onDataChanged);
        bookingHistoryPanel = new BookingHistoryPanel(currentUser, reservationService);

        contentCards.setBackground(UITheme.BG_CANVAS);
        contentCards.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        contentCards.add(buildOverviewPanel(), CARD_OVERVIEW);
        contentCards.add(bookTicketPanel, CARD_BOOK);
        contentCards.add(cancelTicketPanel, CARD_CANCEL);
        contentCards.add(bookingHistoryPanel, CARD_HISTORY);

        mainArea.add(contentCards, BorderLayout.CENTER);
        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBackground(UITheme.BG_SIDEBAR);
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 20, 16));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBackground(UITheme.BG_SIDEBAR);

        JLabel brand = new JLabel("RAILWAY PORTAL");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 16));
        brand.setForeground(Color.WHITE);
        brand.setAlignmentX(LEFT_ALIGNMENT);

        JLabel userTag = new JLabel("<html><b>" + currentUser.getFullName() + "</b><br/>@"
                + currentUser.getUsername() + "</html>");
        userTag.setFont(UITheme.SUBTITLE_FONT);
        userTag.setForeground(new Color(148, 163, 184));
        userTag.setAlignmentX(LEFT_ALIGNMENT);

        top.add(brand);
        top.add(Box.createVerticalStrut(10));
        top.add(userTag);
        top.add(Box.createVerticalStrut(26));

        addNavButton(top, "Dashboard", CARD_OVERVIEW, "Dashboard Overview");
        addNavButton(top, "Book Ticket", CARD_BOOK, "Book a Ticket");
        addNavButton(top, "Cancel Ticket", CARD_CANCEL, "Cancel Ticket by PNR");
        addNavButton(top, "Booking History", CARD_HISTORY, "My Booking History");

        JButton logoutButton = UITheme.createDangerButton("Logout");
        logoutButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        logoutButton.addActionListener(e -> handleLogout());

        sidebar.add(top, BorderLayout.NORTH);
        sidebar.add(logoutButton, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel parent, String text, String cardKey, String pageTitle) {
        JButton btn = new JButton(text);
        btn.setFont(UITheme.BUTTON_FONT);
        btn.setForeground(new Color(226, 232, 240));
        btn.setBackground(UITheme.BG_SIDEBAR);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setAlignmentX(LEFT_ALIGNMENT);

        btn.addActionListener(e -> {
            switchCard(cardKey, pageTitle);
            if (CARD_OVERVIEW.equals(cardKey)) {
                refreshOverviewData();
            } else if (CARD_HISTORY.equals(cardKey)) {
                bookingHistoryPanel.refreshData();
            }
        });

        navButtons.put(cardKey, btn);
        parent.add(btn);
        parent.add(Box.createVerticalStrut(6));
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_LIGHT),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        headerTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        headerTitleLabel.setForeground(UITheme.TEXT_PRIMARY);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setBackground(Color.WHITE);
        JLabel welcomeLabel = new JLabel("Signed in as " + currentUser.getFullName());
        welcomeLabel.setFont(UITheme.SUBTITLE_FONT);
        welcomeLabel.setForeground(UITheme.TEXT_SECONDARY);

        JButton quickBookBtn = UITheme.createPrimaryButton("+ Book Ticket");
        quickBookBtn.addActionListener(e -> switchCard(CARD_BOOK, "Book a Ticket"));

        right.add(welcomeLabel);
        right.add(quickBookBtn);

        header.add(headerTitleLabel, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildOverviewPanel() {
        JPanel overview = new JPanel(new BorderLayout(0, 18));
        overview.setBackground(UITheme.BG_CANVAS);

        // Top stats + quick actions
        JPanel topSection = new JPanel();
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));
        topSection.setBackground(UITheme.BG_CANVAS);

        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        statsGrid.setBackground(UITheme.BG_CANVAS);
        statsGrid.setAlignmentX(LEFT_ALIGNMENT);
        statsGrid.add(createStatCard("Total Bookings", totalBookingsValue, UITheme.PRIMARY));
        statsGrid.add(createStatCard("Confirmed Tickets", confirmedValue, UITheme.SUCCESS));
        statsGrid.add(createStatCard("Cancelled Tickets", cancelledValue, UITheme.DANGER));
        statsGrid.add(createStatCard("Available Trains", trainsCountValue, UITheme.TEXT_PRIMARY));

        JPanel quickCard = UITheme.createCardPanel(18);
        quickCard.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 0));
        quickCard.setAlignmentX(LEFT_ALIGNMENT);
        JLabel quickLabel = new JLabel("Quick Actions: ");
        quickLabel.setFont(UITheme.LABEL_FONT);
        quickLabel.setForeground(UITheme.TEXT_SECONDARY);

        JButton bookAction = UITheme.createPrimaryButton("Book New Ticket");
        JButton cancelAction = UITheme.createDangerButton("Cancel by PNR");
        JButton historyAction = UITheme.createSecondaryButton("View My History");

        bookAction.addActionListener(e -> switchCard(CARD_BOOK, "Book a Ticket"));
        cancelAction.addActionListener(e -> switchCard(CARD_CANCEL, "Cancel Ticket by PNR"));
        historyAction.addActionListener(e -> {
            switchCard(CARD_HISTORY, "My Booking History");
            bookingHistoryPanel.refreshData();
        });

        quickCard.add(quickLabel);
        quickCard.add(bookAction);
        quickCard.add(cancelAction);
        quickCard.add(historyAction);

        topSection.add(statsGrid);
        topSection.add(Box.createVerticalStrut(14));
        topSection.add(quickCard);

        // Trains directory table
        JPanel trainsCard = UITheme.createCardPanel(18);
        trainsCard.setLayout(new BorderLayout(0, 10));
        JLabel trainsTitle = new JLabel("Available Trains Directory");
        trainsTitle.setFont(UITheme.SECTION_FONT);
        trainsTitle.setForeground(UITheme.TEXT_PRIMARY);

        JTable trainsTable = new JTable(trainsTableModel);
        trainsTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        trainsTable.setRowHeight(30);
        trainsTable.setGridColor(new Color(226, 232, 240));
        trainsTable.getTableHeader().setFont(UITheme.LABEL_FONT);
        trainsTable.getTableHeader().setBackground(new Color(248, 250, 252));

        JScrollPane tableScroll = new JScrollPane(trainsTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_LIGHT));

        trainsCard.add(trainsTitle, BorderLayout.NORTH);
        trainsCard.add(tableScroll, BorderLayout.CENTER);

        overview.add(topSection, BorderLayout.NORTH);
        overview.add(trainsCard, BorderLayout.CENTER);
        return overview;
    }

    private JPanel createStatCard(String labelText, JLabel valueLabel, Color accentColor) {
        JPanel card = UITheme.createCardPanel(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel title = new JLabel(labelText);
        title.setFont(UITheme.LABEL_FONT);
        title.setForeground(UITheme.TEXT_SECONDARY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        valueLabel.setForeground(accentColor);
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);

        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLabel);
        return card;
    }

    private void switchCard(String cardKey, String pageTitle) {
        cardLayout.show(contentCards, cardKey);
        headerTitleLabel.setText(pageTitle);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(cardKey);
            JButton btn = entry.getValue();
            btn.setBackground(active ? UITheme.PRIMARY : UITheme.BG_SIDEBAR);
            btn.setForeground(active ? Color.WHITE : new Color(226, 232, 240));
        }
    }

    private void refreshOverviewData() {
        SwingWorker<OverviewSnapshot, Void> worker = new SwingWorker<>() {
            @Override
            protected OverviewSnapshot doInBackground() throws Exception {
                List<Reservation> bookings = reservationService.getUserBookings(currentUser.getUserId());
                List<Train> trains = trainService.getAllTrains();
                return new OverviewSnapshot(bookings, trains);
            }

            @Override
            protected void done() {
                try {
                    OverviewSnapshot snap = get();
                    int total = snap.bookings.size();
                    int confirmed = 0;
                    int cancelled = 0;
                    for (Reservation r : snap.bookings) {
                        if (r.getStatus() == ReservationStatus.CONFIRMED) {
                            confirmed++;
                        } else {
                            cancelled++;
                        }
                    }
                    totalBookingsValue.setText(String.valueOf(total));
                    confirmedValue.setText(String.valueOf(confirmed));
                    cancelledValue.setText(String.valueOf(cancelled));
                    trainsCountValue.setText(String.valueOf(snap.trains.size()));

                    trainsTableModel.setRowCount(0);
                    for (Train t : snap.trains) {
                        trainsTableModel.addRow(new Object[]{
                                t.getTrainNumber(),
                                t.getTrainName(),
                                t.getSourceStation(),
                                t.getDestinationStation(),
                                t.getDepartureTime(),
                                t.getArrivalTime(),
                                "Rs. " + t.getBaseFare(),
                                t.getTotalSeats()
                        });
                    }
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private void handleLogout() {
        if (UITheme.showConfirm(this, "Logout", "Sign out of your account?")) {
            new LoginFrame(currentUser.getUsername()).setVisible(true);
            dispose();
        }
    }

    private record OverviewSnapshot(List<Reservation> bookings, List<Train> trains) {
    }
}
