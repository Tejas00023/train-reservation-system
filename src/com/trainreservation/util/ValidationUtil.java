package com.trainreservation.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Central input validation helpers for registration, login, booking, and cancellation.
 */
public final class ValidationUtil {

    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,99}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,30}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{10,14}$");
    private static final Pattern TRAIN_NO_PATTERN = Pattern.compile("^[A-Za-z0-9]{4,10}$");
    private static final Pattern PNR_PATTERN = Pattern.compile("^[A-Z0-9]{6,12}$");
    private static final Set<String> VALID_GENDERS = Set.of("Male", "Female", "Other");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validateFullName(String fullName, String fieldLabel) {
        String cleaned = requireNonBlank(fullName, fieldLabel);
        if (!NAME_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(
                    fieldLabel + " must be 2-100 characters and contain only letters, spaces, dots, hyphens, or apostrophes.");
        }
        return cleaned;
    }

    public static String validateUsername(String username) {
        String cleaned = requireNonBlank(username, "Username");
        if (!USERNAME_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(
                    "Username must be 3-30 characters and use only letters, numbers, or underscores.");
        }
        return cleaned;
    }

    public static String validateEmail(String email) {
        String cleaned = requireNonBlank(email, "Email");
        if (cleaned.length() > 120 || !EMAIL_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        return cleaned.toLowerCase();
    }

    public static String validatePhone(String phone, String fieldLabel) {
        String cleaned = requireNonBlank(phone, fieldLabel).replaceAll("[\\s-]", "");
        if (!PHONE_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(fieldLabel + " must be 10 to 14 digits (optional leading +).");
        }
        return cleaned;
    }

    public static String validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            throw new IllegalArgumentException("Password must contain at least one letter and one number.");
        }
        return password;
    }

    public static String validateTrainNumber(String trainNumber) {
        String cleaned = requireNonBlank(trainNumber, "Train number").toUpperCase();
        if (!TRAIN_NO_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException("Train number must be 4-10 letters or digits.");
        }
        return cleaned;
    }

    public static int validateAge(String ageText) {
        String cleaned = requireNonBlank(ageText, "Passenger age");
        int age;
        try {
            age = Integer.parseInt(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Passenger age must be a valid whole number.");
        }
        if (age < 1 || age > 120) {
            throw new IllegalArgumentException("Passenger age must be between 1 and 120.");
        }
        return age;
    }

    public static String validateGender(String gender) {
        String cleaned = requireNonBlank(gender, "Passenger gender");
        for (String allowed : VALID_GENDERS) {
            if (allowed.equalsIgnoreCase(cleaned)) {
                return allowed;
            }
        }
        throw new IllegalArgumentException("Passenger gender must be Male, Female, or Other.");
    }

    public static LocalDate parseAndValidateJourneyDate(String dateText) {
        String cleaned = requireNonBlank(dateText, "Journey date");
        LocalDate date;
        try {
            date = LocalDate.parse(cleaned);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Journey date must be in YYYY-MM-DD format.");
        }
        return validateJourneyDate(date);
    }

    public static LocalDate validateJourneyDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Journey date is required.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Journey date cannot be in the past.");
        }
        return date;
    }

    public static String validateStation(String station, String fieldLabel) {
        String cleaned = requireNonBlank(station, fieldLabel);
        if (cleaned.length() < 2 || cleaned.length() > 80) {
            throw new IllegalArgumentException(fieldLabel + " must be 2-80 characters.");
        }
        return cleaned;
    }

    public static String validatePnr(String pnr) {
        String cleaned = requireNonBlank(pnr, "PNR number").toUpperCase();
        if (!PNR_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException("PNR must be 6-12 alphanumeric characters (e.g., PNR12345678).");
        }
        return cleaned;
    }
}
