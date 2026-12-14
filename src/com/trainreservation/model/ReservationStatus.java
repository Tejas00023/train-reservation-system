package com.trainreservation.model;

/**
 * Lifecycle status of a train reservation.
 */
public enum ReservationStatus {

    CONFIRMED,
    CANCELLED;

    public static ReservationStatus fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Reservation status cannot be null.");
        }
        return ReservationStatus.valueOf(value.trim().toUpperCase());
    }
}
