package com.trainreservation.model;

/**
 * Travel classes supported by the reservation system, matching the DB ENUM.
 */
public enum ClassType {

    SL("SL", "Sleeper (SL)", 1.00, "S"),
    AC_3("3A", "AC 3 Tier (3A)", 1.80, "B"),
    AC_2("2A", "AC 2 Tier (2A)", 2.50, "A"),
    AC_1("1A", "AC First Class (1A)", 3.80, "H"),
    CC("CC", "AC Chair Car (CC)", 1.40, "C");

    private final String code;
    private final String displayName;
    private final double fareMultiplier;
    private final String coachPrefix;

    ClassType(String code, String displayName, double fareMultiplier, String coachPrefix) {
        this.code = code;
        this.displayName = displayName;
        this.fareMultiplier = fareMultiplier;
        this.coachPrefix = coachPrefix;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getFareMultiplier() {
        return fareMultiplier;
    }

    public String getCoachPrefix() {
        return coachPrefix;
    }

    public static ClassType fromCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("Class type code cannot be null.");
        }
        String normalized = code.trim().toUpperCase();
        for (ClassType type : values()) {
            if (type.code.equals(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown class type: " + code);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
