package com.trainreservation.service;

import com.trainreservation.dao.TrainDAO;
import com.trainreservation.model.Train;
import com.trainreservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Provides train lookup (for auto train name) and schedule listing.
 */
public class TrainService {

    private final TrainDAO trainDAO;

    public TrainService() {
        this(new TrainDAO());
    }

    public TrainService(TrainDAO trainDAO) {
        this.trainDAO = trainDAO;
    }

    /**
     * Validates the train number and returns the matching Train, if present.
     */
    public Optional<Train> findByTrainNumber(String trainNumber) throws SQLException {
        String validTrainNo = ValidationUtil.validateTrainNumber(trainNumber);
        return trainDAO.findByTrainNumber(validTrainNo);
    }

    /**
     * Non-throwing lookup used for live auto-fill as the user types a train number.
     */
    public Optional<Train> lookupQuietly(String trainNumber) throws SQLException {
        if (trainNumber == null) {
            return Optional.empty();
        }
        String trimmed = trainNumber.trim().toUpperCase();
        if (trimmed.length() < 4 || trimmed.length() > 10) {
            return Optional.empty();
        }
        return trainDAO.findByTrainNumber(trimmed);
    }

    public List<Train> getAllTrains() throws SQLException {
        return trainDAO.findAll();
    }
}
