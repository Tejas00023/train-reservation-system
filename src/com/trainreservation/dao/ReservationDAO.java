package com.trainreservation.dao;

import com.trainreservation.config.DatabaseConnection;
import com.trainreservation.model.ClassType;
import com.trainreservation.model.Reservation;
import com.trainreservation.model.ReservationStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Data access object for reservations. Enforces per-user ticket access and seat locking.
 */
public class ReservationDAO {

    /**
     * Counts all CONFIRMED seats on a train for a given date inside an open transaction.
     */
    public int countConfirmedByTrainAndDateForUpdate(Connection conn, String trainNumber,
                                                     LocalDate journeyDate) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations "
                   + "WHERE train_number = ? AND journey_date = ? AND status = 'CONFIRMED' FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trainNumber);
            ps.setDate(2, Date.valueOf(journeyDate));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    /**
     * Locks and returns all currently CONFIRMED seat numbers for a train, date, and class
     * within an active transaction so two concurrent bookings cannot receive the same seat.
     */
    public Set<String> findConfirmedSeatsForUpdate(Connection conn, String trainNumber,
                                                   LocalDate journeyDate, ClassType classType) throws SQLException {
        String sql = "SELECT seat_number FROM reservations "
                   + "WHERE train_number = ? AND journey_date = ? AND class_type = ? AND status = 'CONFIRMED' "
                   + "FOR UPDATE";
        Set<String> occupied = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trainNumber);
            ps.setDate(2, Date.valueOf(journeyDate));
            ps.setString(3, classType.getCode());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    occupied.add(rs.getString("seat_number"));
                }
            }
        }
        return occupied;
    }

    public boolean existsByPnr(Connection conn, String pnrNumber) throws SQLException {
        String sql = "SELECT 1 FROM reservations WHERE pnr_number = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pnrNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insert(Connection conn, Reservation res) throws SQLException {
        String sql = "INSERT INTO reservations "
                   + "(pnr_number, user_id, train_number, passenger_name, passenger_age, passenger_gender, "
                   + "passenger_phone, class_type, journey_date, from_station, to_station, seat_number, fare, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, res.getPnrNumber());
            ps.setInt(2, res.getUserId());
            ps.setString(3, res.getTrainNumber());
            ps.setString(4, res.getPassengerName());
            ps.setInt(5, res.getPassengerAge());
            ps.setString(6, res.getPassengerGender());
            ps.setString(7, res.getPassengerPhone());
            ps.setString(8, res.getClassType().getCode());
            ps.setDate(9, Date.valueOf(res.getJourneyDate()));
            ps.setString(10, res.getFromStation());
            ps.setString(11, res.getToStation());
            ps.setString(12, res.getSeatNumber());
            ps.setBigDecimal(13, res.getFare());
            ps.setString(14, res.getStatus().name());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    res.setReservationId(keys.getInt(1));
                }
            }
        }
    }

    /**
     * Looks up a ticket by PNR only if it belongs to the specified user.
     */
    public Optional<Reservation> findByPnrAndUserId(String pnrNumber, int userId) throws SQLException {
        String sql = "SELECT r.reservation_id, r.pnr_number, r.user_id, r.train_number, t.train_name, "
                   + "r.passenger_name, r.passenger_age, r.passenger_gender, r.passenger_phone, "
                   + "r.class_type, r.journey_date, r.from_station, r.to_station, r.seat_number, "
                   + "r.fare, r.status, r.booked_at, r.cancelled_at "
                   + "FROM reservations r "
                   + "JOIN trains t ON r.train_number = t.train_number "
                   + "WHERE r.pnr_number = ? AND r.user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pnrNumber);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Cancels a confirmed ticket only if it belongs to the specified user.
     */
    public boolean cancelByPnrAndUserId(String pnrNumber, int userId) throws SQLException {
        String sql = "UPDATE reservations "
                   + "SET status = 'CANCELLED', cancelled_at = CURRENT_TIMESTAMP "
                   + "WHERE pnr_number = ? AND user_id = ? AND status = 'CONFIRMED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pnrNumber);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Returns all reservations belonging to the specified user, newest first.
     */
    public List<Reservation> findByUserId(int userId) throws SQLException {
        String sql = "SELECT r.reservation_id, r.pnr_number, r.user_id, r.train_number, t.train_name, "
                   + "r.passenger_name, r.passenger_age, r.passenger_gender, r.passenger_phone, "
                   + "r.class_type, r.journey_date, r.from_station, r.to_station, r.seat_number, "
                   + "r.fare, r.status, r.booked_at, r.cancelled_at "
                   + "FROM reservations r "
                   + "JOIN trains t ON r.train_number = t.train_number "
                   + "WHERE r.user_id = ? "
                   + "ORDER BY r.booked_at DESC, r.reservation_id DESC";
        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        Reservation res = new Reservation();
        res.setReservationId(rs.getInt("reservation_id"));
        res.setPnrNumber(rs.getString("pnr_number"));
        res.setUserId(rs.getInt("user_id"));
        res.setTrainNumber(rs.getString("train_number"));
        res.setTrainName(rs.getString("train_name"));
        res.setPassengerName(rs.getString("passenger_name"));
        res.setPassengerAge(rs.getInt("passenger_age"));
        res.setPassengerGender(rs.getString("passenger_gender"));
        res.setPassengerPhone(rs.getString("passenger_phone"));
        res.setClassType(ClassType.fromCode(rs.getString("class_type")));
        res.setJourneyDate(rs.getDate("journey_date").toLocalDate());
        res.setFromStation(rs.getString("from_station"));
        res.setToStation(rs.getString("to_station"));
        res.setSeatNumber(rs.getString("seat_number"));
        res.setFare(rs.getBigDecimal("fare"));
        res.setStatus(ReservationStatus.fromString(rs.getString("status")));

        Timestamp bookedAt = rs.getTimestamp("booked_at");
        if (bookedAt != null) {
            res.setBookedAt(bookedAt.toLocalDateTime());
        }
        Timestamp cancelledAt = rs.getTimestamp("cancelled_at");
        if (cancelledAt != null) {
            res.setCancelledAt(cancelledAt.toLocalDateTime());
        }
        return res;
    }
}
