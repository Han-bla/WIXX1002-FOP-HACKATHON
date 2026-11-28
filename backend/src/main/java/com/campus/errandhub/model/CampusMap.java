package com.campus.errandhub.model;

import java.util.Locale;

/**
 * The fixed campus map used by the Smart Errand Assistant.
 *
 * <p>Every location is a plain String in a String[] array, and travel times are
 * stored in a symmetric int[][] matrix. No Collections Framework type is used.
 * The values are walking-time estimates in minutes for the MVP; a real campus
 * could replace this class with data from a map service later.</p>
 *
 * <p>Unknown locations are not rejected. They use
 * {@link #DEFAULT_TRAVEL_MINUTES} and the scheduler adds a warning, so a vendor
 * can still use a location name that is not in the matrix yet.</p>
 */
public final class CampusMap {

    /** Used when one end of a journey is not in the matrix. */
    public static final int DEFAULT_TRAVEL_MINUTES = 15;

    /** Order matters: TRAVEL_MINUTES[row][column] uses these indexes. */
    private static final String[] LOCATIONS = {
            "Library",
            "Block A",
            "Block B",
            "Block C",
            "Student Center",
            "Hostel",
            "Main Gate",
            "Sports Complex",
            "Cafeteria"
    };

    /**
     * Symmetric walking-time matrix in minutes.
     * Row and column order is exactly the LOCATIONS order above.
     */
    private static final int[][] TRAVEL_MINUTES = {
            // Library, Block A, Block B, Block C, Student Center, Hostel, Main Gate, Sports Complex, Cafeteria
            {0, 4, 6, 8, 5, 10, 12, 7, 3},
            {4, 0, 3, 6, 4, 11, 10, 9, 5},
            {6, 3, 0, 4, 3, 9, 8, 10, 6},
            {8, 6, 4, 0, 5, 8, 6, 11, 7},
            {5, 4, 3, 5, 0, 9, 7, 8, 2},
            {10, 11, 9, 8, 9, 0, 14, 12, 8},
            {12, 10, 8, 6, 7, 14, 0, 13, 9},
            {7, 9, 10, 11, 8, 12, 13, 0, 10},
            {3, 5, 6, 7, 2, 8, 9, 10, 0}
    };

    private CampusMap() {
        // utility class: never instantiated
    }

    /**
     * Returns the walking time between two campus locations.
     * Same known location = 0 minutes. Unknown location = default estimate.
     */
    public static int minutesBetween(String from, String to) {
        String start = normalize(from);
        String end = normalize(to);
        if (start.isEmpty() || end.isEmpty()) {
            return DEFAULT_TRAVEL_MINUTES;
        }
        if (start.equals(end)) {
            return 0;
        }
        int fromIndex = indexOf(start);
        int toIndex = indexOf(end);
        if (fromIndex < 0 || toIndex < 0) {
            return DEFAULT_TRAVEL_MINUTES;
        }
        return TRAVEL_MINUTES[fromIndex][toIndex];
    }

    /** True when the location is one of the names in the matrix. */
    public static boolean isKnown(String location) {
        return indexOf(normalize(location)) >= 0;
    }

    /** Returns a copy so callers cannot change the matrix's location list. */
    public static String[] getLocations() {
        String[] copy = new String[LOCATIONS.length];
        for (int i = 0; i < LOCATIONS.length; i++) {
            copy[i] = LOCATIONS[i];
        }
        return copy;
    }

    /** Returns a copy of the travel-time matrix. */
    public static int[][] getTravelMinutes() {
        int[][] copy = new int[TRAVEL_MINUTES.length][];
        for (int row = 0; row < TRAVEL_MINUTES.length; row++) {
            copy[row] = new int[TRAVEL_MINUTES[row].length];
            for (int column = 0; column < TRAVEL_MINUTES[row].length; column++) {
                copy[row][column] = TRAVEL_MINUTES[row][column];
            }
        }
        return copy;
    }

    /**
     * Case-insensitive, whitespace-tolerant comparison key. "Block-A" and
     * " block  a " both become "block a".
     */
    public static String normalize(String location) {
        if (location == null) {
            return "";
        }
        String lower = location.trim().toLowerCase(Locale.ROOT);
        StringBuilder cleaned = new StringBuilder();
        boolean previousWasSpace = false;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (c == '-' || c == '_' || Character.isWhitespace(c)) {
                if (cleaned.length() > 0 && !previousWasSpace) {
                    cleaned.append(' ');
                    previousWasSpace = true;
                }
            } else {
                cleaned.append(c);
                previousWasSpace = false;
            }
        }
        String result = cleaned.toString();
        if (result.endsWith(" ")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static int indexOf(String normalizedLocation) {
        if (normalizedLocation.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < LOCATIONS.length; i++) {
            if (normalize(LOCATIONS[i]).equals(normalizedLocation)) {
                return i;
            }
        }
        return -1;
    }
}
