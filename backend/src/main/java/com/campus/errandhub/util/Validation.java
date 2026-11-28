package com.campus.errandhub.util;

import com.campus.errandhub.exception.InvalidDataException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * Small, reusable field validators.
 *
 * <p>Every method either returns a clean value or throws InvalidDataException.
 * Keeping the rules here means Student, Vendor, ServiceListing and Booking all
 * validate the same way. This class uses no Collections Framework types.</p>
 */
public final class Validation {

    private Validation() {
        // utility class: never instantiated
    }

    public static String requireText(String value, String fieldName) {
        if (value == null) {
            throw new InvalidDataException(fieldName + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidDataException(fieldName + " must not be empty.");
        }
        return trimmed;
    }

    public static String requireUsername(String value) {
        String username = requireText(value, "username");
        if (username.length() < 3 || username.length() > 20) {
            throw new InvalidDataException("username must be 3 to 20 characters long.");
        }
        for (int i = 0; i < username.length(); i++) {
            char c = username.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_' && c != '.') {
                throw new InvalidDataException("username may contain only letters, digits, '_' and '.'.");
            }
        }
        return username;
    }

    public static String requireEmail(String value) {
        String email = requireText(value, "email").toLowerCase(Locale.ROOT);
        int at = email.indexOf('@');
        int dot = email.lastIndexOf('.');
        if (at < 1 || dot <= at + 1 || dot == email.length() - 1) {
            throw new InvalidDataException("email is not a valid address: " + email);
        }
        return email;
    }

    public static String requirePhone(String value) {
        String phone = requireText(value, "phone");
        if (phone.length() < 7) {
            throw new InvalidDataException("phone must have at least 7 characters.");
        }
        for (int i = 0; i < phone.length(); i++) {
            char c = phone.charAt(i);
            if (!Character.isDigit(c) && c != '+' && c != '-' && c != ' ') {
                throw new InvalidDataException("phone may contain only digits, '+', '-' and spaces.");
            }
        }
        return phone;
    }

    /**
     * Passwords are checked before hashing. They are never trimmed: a space can
     * be a real character in a password. The rule is simple enough for beginners
     * and strong enough for an MVP: 8-64 characters with at least one letter
     * and one digit.
     */
    public static String requirePassword(String value) {
        if (value == null) {
            throw new InvalidDataException("password is required.");
        }
        if (value.length() < 8 || value.length() > 64) {
            throw new InvalidDataException("password must be 8 to 64 characters long.");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            throw new InvalidDataException("password must contain at least one letter and one digit.");
        }
        return value;
    }

    public static String requireTime(String value, String fieldName) {
        String time = requireText(value, fieldName);
        if (time.length() != 5 || time.charAt(2) != ':') {
            throw new InvalidDataException(fieldName + " must use HH:mm format, for example 08:30.");
        }
        int hour = twoDigits(time, 0, fieldName);
        int minute = twoDigits(time, 3, fieldName);
        if (hour > 23 || minute > 59) {
            throw new InvalidDataException(fieldName + " is not a valid time: " + time);
        }
        return time;
    }

    /** Converts "HH:mm" into minutes after midnight (used for opening-hours checks). */
    public static int minutesOfDay(String value, String fieldName) {
        String time = requireTime(value, fieldName);
        return Integer.parseInt(time.substring(0, 2)) * 60 + Integer.parseInt(time.substring(3, 5));
    }

    public static String requireDate(String value, String fieldName) {
        String date = requireText(value, fieldName);
        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException ex) {
            throw new InvalidDataException(fieldName + " must use yyyy-MM-dd format, for example 2026-12-01.");
        }
        return date;
    }

    public static String requireDateTime(String value, String fieldName) {
        String dateTime = requireText(value, fieldName);
        try {
            LocalDateTime.parse(dateTime);
        } catch (DateTimeParseException ex) {
            throw new InvalidDataException(fieldName + " must use yyyy-MM-ddTHH:mm format, for example 2026-12-01T18:00.");
        }
        return dateTime;
    }

    public static int requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new InvalidDataException(fieldName + " must be greater than zero.");
        }
        return value;
    }

    public static int requireNonNegative(int value, String fieldName) {
        if (value < 0) {
            throw new InvalidDataException(fieldName + " must not be negative.");
        }
        return value;
    }

    public static double requireNonNegative(double value, String fieldName) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0) {
            throw new InvalidDataException(fieldName + " must be a valid number that is not negative.");
        }
        return value;
    }

    public static int requireRange(int value, int min, int max, String fieldName) {
        if (value < min || value > max) {
            throw new InvalidDataException(fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    private static int twoDigits(String time, int start, String fieldName) {
        char first = time.charAt(start);
        char second = time.charAt(start + 1);
        if (!Character.isDigit(first) || !Character.isDigit(second)) {
            throw new InvalidDataException(fieldName + " must use HH:mm format, for example 08:30.");
        }
        return (first - '0') * 10 + (second - '0');
    }
}
