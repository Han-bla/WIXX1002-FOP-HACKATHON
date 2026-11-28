package com.campus.errandhub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CampusMapTest {

    @Test
    void travelMatrixIsSymmetricAndZeroOnTheDiagonal() {
        int[][] matrix = CampusMap.getTravelMinutes();
        for (int row = 0; row < matrix.length; row++) {
            assertEquals(0, matrix[row][row]);
            for (int column = 0; column < matrix[row].length; column++) {
                assertEquals(matrix[row][column], matrix[column][row],
                        "matrix must be symmetric at " + row + "," + column);
            }
        }
    }

    @Test
    void knownLocationsUseTheMatrix() {
        assertEquals(0, CampusMap.minutesBetween("Library", "Library"));
        assertEquals(8, CampusMap.minutesBetween("Library", "Block C"));
        assertEquals(8, CampusMap.minutesBetween("Block C", "Library"));
        assertEquals(2, CampusMap.minutesBetween("Student Center", "Cafeteria"));
    }

    @Test
    void unknownLocationsUseTheDefaultEstimate() {
        assertEquals(CampusMap.DEFAULT_TRAVEL_MINUTES,
                CampusMap.minutesBetween("Library", "Rooftop"));
        assertEquals(CampusMap.DEFAULT_TRAVEL_MINUTES,
                CampusMap.minutesBetween("Rooftop", "Block A"));
        assertFalse(CampusMap.isKnown("Rooftop"));
        assertTrue(CampusMap.isKnown("block-c"));
    }

    @Test
    void normalizationIgnoresCaseAndSeparators() {
        assertEquals("block a", CampusMap.normalize("  Block-A  "));
        assertEquals("student center", CampusMap.normalize("STUDENT_CENTER"));
        assertEquals(4, CampusMap.minutesBetween("block-a", "library"));
    }

    @Test
    void locationListIsACopy() {
        String[] first = CampusMap.getLocations();
        String[] second = CampusMap.getLocations();
        assertNotSame(first, second);
        first[0] = "Changed";
        assertEquals("Library", second[0]);
    }
}
