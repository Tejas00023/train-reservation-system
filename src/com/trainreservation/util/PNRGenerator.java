package com.trainreservation.util;

import java.security.SecureRandom;

/**
 * Generates candidate unique PNR codes (e.g., PNR84920173).
 */
public final class PNRGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String PREFIX = "PNR";
    private static final int DIGIT_COUNT = 8;

    private PNRGenerator() {
    }

    /**
     * Returns an 11-character PNR code starting with "PNR" followed by 8 digits.
     */
    public static String generate() {
        StringBuilder sb = new StringBuilder(PREFIX.length() + DIGIT_COUNT);
        sb.append(PREFIX);
        for (int i = 0; i < DIGIT_COUNT; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}
