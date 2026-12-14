package com.trainreservation.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;

/**
 * Represents a train entry from the trains master table.
 */
public class Train {

    private String trainNumber;
    private String trainName;
    private String sourceStation;
    private String destinationStation;
    private LocalTime departureTime;
    private LocalTime arrivalTime;
    private BigDecimal baseFare;
    private int totalSeats;

    public Train() {
    }

    public Train(String trainNumber, String trainName, String sourceStation, String destinationStation,
                 LocalTime departureTime, LocalTime arrivalTime, BigDecimal baseFare, int totalSeats) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.sourceStation = sourceStation;
        this.destinationStation = destinationStation;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.baseFare = baseFare;
        this.totalSeats = totalSeats;
    }

    /**
     * Computes ticket fare for the given travel class.
     */
    public BigDecimal calculateFare(ClassType classType) {
        if (baseFare == null || classType == null) {
            return BigDecimal.ZERO;
        }
        return baseFare
                .multiply(BigDecimal.valueOf(classType.getFareMultiplier()))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainName(String trainName) {
        this.trainName = trainName;
    }

    public String getSourceStation() {
        return sourceStation;
    }

    public void setSourceStation(String sourceStation) {
        this.sourceStation = sourceStation;
    }

    public String getDestinationStation() {
        return destinationStation;
    }

    public void setDestinationStation(String destinationStation) {
        this.destinationStation = destinationStation;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(LocalTime departureTime) {
        this.departureTime = departureTime;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public void setArrivalTime(LocalTime arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    public BigDecimal getBaseFare() {
        return baseFare;
    }

    public void setBaseFare(BigDecimal baseFare) {
        this.baseFare = baseFare;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(int totalSeats) {
        this.totalSeats = totalSeats;
    }

    @Override
    public String toString() {
        return trainNumber + " - " + trainName;
    }
}
