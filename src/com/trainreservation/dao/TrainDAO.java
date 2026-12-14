package com.trainreservation.dao;

import com.trainreservation.config.DatabaseConnection;
import com.trainreservation.model.Train;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access object for the trains master table.
 */
public class TrainDAO {

    public Optional<Train> findByTrainNumber(String trainNumber) throws SQLException {
        String sql = "SELECT train_number, train_name, source_station, destination_station, "
                   + "departure_time, arrival_time, base_fare, total_seats "
                   + "FROM trains WHERE train_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trainNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Loads and locks the train row inside an open transaction to serialize seat allocation.
     */
    public Optional<Train> findByTrainNumberForUpdate(Connection conn, String trainNumber) throws SQLException {
        String sql = "SELECT train_number, train_name, source_station, destination_station, "
                   + "departure_time, arrival_time, base_fare, total_seats "
                   + "FROM trains WHERE train_number = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trainNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<Train> findAll() throws SQLException {
        String sql = "SELECT train_number, train_name, source_station, destination_station, "
                   + "departure_time, arrival_time, base_fare, total_seats "
                   + "FROM trains ORDER BY train_number ASC";
        List<Train> trains = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                trains.add(mapRow(rs));
            }
        }
        return trains;
    }

    private Train mapRow(ResultSet rs) throws SQLException {
        Train train = new Train();
        train.setTrainNumber(rs.getString("train_number"));
        train.setTrainName(rs.getString("train_name"));
        train.setSourceStation(rs.getString("source_station"));
        train.setDestinationStation(rs.getString("destination_station"));
        train.setDepartureTime(rs.getTime("departure_time").toLocalTime());
        train.setArrivalTime(rs.getTime("arrival_time").toLocalTime());
        train.setBaseFare(rs.getBigDecimal("base_fare"));
        train.setTotalSeats(rs.getInt("total_seats"));
        return train;
    }
}
