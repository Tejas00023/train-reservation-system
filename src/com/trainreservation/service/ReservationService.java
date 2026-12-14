package com.trainreservation.service;

import com.trainreservation.config.DatabaseConnection;
import com.trainreservation.dao.ReservationDAO;
import com.trainreservation.dao.TrainDAO;
import com.trainreservation.model.ClassType;
import com.trainreservation.model.Reservation;
import com.trainreservation.model.ReservationStatus;
import com.trainreservation.model.Train;
import com.trainreservation.util.PNRGenerator;
import com.trainreservation.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Business logic for booking, viewing, and cancelling train reservations.
 */
public class ReservationService {

    private static final int SEATS_PER_COACH = 72;
    private static final int MAX_PNR_ATTEMPTS = 10;

    private final TrainDAO trainDAO;
    private final ReservationDAO reservationDAO;

    public ReservationService() {
        this(new TrainDAO(), new ReservationDAO());
    }

    public ReservationService(TrainDAO trainDAO, ReservationDAO reservationDAO) {
        this.trainDAO = trainDAO;
        this.reservationDAO = reservationDAO;
    }

    /**
     * Validates inputs, checks that the journey date is not in the past, and executes
     * total-seat checks, seat allocation, and PNR creation in a single DB transaction.
     */
    public Reservation bookTicket(int userId, String trainNumber, String passengerName, String ageText,
                                  String gender, String phone, ClassType classType,
                                  LocalDate journeyDate, String fromStation, String toStation) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("You must be logged in to book a ticket.");
        }
        String validTrainNo = ValidationUtil.validateTrainNumber(trainNumber);
        String validPassengerName = ValidationUtil.validateFullName(passengerName, "Passenger name");
        int validAge = ValidationUtil.validateAge(ageText);
        String validGender = ValidationUtil.validateGender(gender);
        String validPhone = ValidationUtil.validatePhone(phone, "Passenger phone");
        if (classType == null) {
            throw new IllegalArgumentException("Please select a travel class.");
        }
        LocalDate validDate = ValidationUtil.validateJourneyDate(journeyDate);
        String validFrom = ValidationUtil.validateStation(fromStation, "From station");
        String validTo = ValidationUtil.validateStation(toStation, "To station");
        if (validFrom.equalsIgnoreCase(validTo)) {
            throw new IllegalArgumentException("From and To stations cannot be the same.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Train train = trainDAO.findByTrainNumberForUpdate(conn, validTrainNo)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Train number '" + validTrainNo + "' was not found."));

                int confirmedOnDate = reservationDAO.countConfirmedByTrainAndDateForUpdate(
                        conn, train.getTrainNumber(), validDate);
                if (confirmedOnDate >= train.getTotalSeats()) {
                    throw new IllegalStateException(
                            "No seats available on train " + train.getTrainNumber() + " for " + validDate + ".");
                }

                Set<String> occupiedSeats = reservationDAO.findConfirmedSeatsForUpdate(
                        conn, train.getTrainNumber(), validDate, classType);
                String assignedSeat = allocateNextSeat(classType, train.getTotalSeats(), occupiedSeats);
                String uniquePnr = generateUniquePnr(conn);

                Reservation reservation = new Reservation();
                reservation.setPnrNumber(uniquePnr);
                reservation.setUserId(userId);
                reservation.setTrainNumber(train.getTrainNumber());
                reservation.setTrainName(train.getTrainName());
                reservation.setPassengerName(validPassengerName);
                reservation.setPassengerAge(validAge);
                reservation.setPassengerGender(validGender);
                reservation.setPassengerPhone(validPhone);
                reservation.setClassType(classType);
                reservation.setJourneyDate(validDate);
                reservation.setFromStation(validFrom);
                reservation.setToStation(validTo);
                reservation.setSeatNumber(assignedSeat);
                reservation.setFare(train.calculateFare(classType));
                reservation.setStatus(ReservationStatus.CONFIRMED);
                reservation.setBookedAt(LocalDateTime.now());

                reservationDAO.insert(conn, reservation);
                conn.commit();
                return reservation;
            } catch (Exception e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                if (e instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (e instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new IllegalStateException("Ticket booking failed.", e);
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    /**
     * Looks up a ticket by PNR only if it belongs to the logged-in user.
     */
    public Optional<Reservation> getTicketByPnrForUser(String pnrInput, int userId) throws SQLException {
        String validPnr = ValidationUtil.validatePnr(pnrInput);
        return reservationDAO.findByPnrAndUserId(validPnr, userId);
    }

    /**
     * Cancels a confirmed ticket by PNR only if it belongs to the logged-in user.
     */
    public Reservation cancelTicket(String pnrInput, int userId) throws SQLException {
        String validPnr = ValidationUtil.validatePnr(pnrInput);
        Reservation existing = reservationDAO.findByPnrAndUserId(validPnr, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No ticket found with PNR " + validPnr + " for your account."));

        if (existing.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Ticket " + validPnr + " is already cancelled.");
        }

        boolean cancelled = reservationDAO.cancelByPnrAndUserId(validPnr, userId);
        if (!cancelled) {
            throw new IllegalStateException("Unable to cancel ticket " + validPnr + ".");
        }

        return reservationDAO.findByPnrAndUserId(validPnr, userId).orElse(existing);
    }

    /**
     * Returns all bookings belonging to the logged-in user.
     */
    public List<Reservation> getUserBookings(int userId) throws SQLException {
        return reservationDAO.findByUserId(userId);
    }

    private String allocateNextSeat(ClassType classType, int totalSeats, Set<String> occupiedSeats) {
        for (int index = 1; index <= totalSeats; index++) {
            int coachNumber = ((index - 1) / SEATS_PER_COACH) + 1;
            int seatInCoach = ((index - 1) % SEATS_PER_COACH) + 1;
            String candidate = String.format("%s%d-%02d", classType.getCoachPrefix(), coachNumber, seatInCoach);
            if (!occupiedSeats.contains(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("No seats remaining in " + classType.getDisplayName() + ".");
    }

    private String generateUniquePnr(Connection conn) throws SQLException {
        for (int attempt = 0; attempt < MAX_PNR_ATTEMPTS; attempt++) {
            String candidate = PNRGenerator.generate();
            if (!reservationDAO.existsByPnr(conn, candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique PNR. Please try again.");
    }
}
