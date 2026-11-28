package com.campus.errandhub.model;

import com.campus.errandhub.exception.ErrandPlanningException;
import com.campus.errandhub.exception.InvalidDataException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ErrandPlanTest {

    @Test
    void planStoresOrderedStopsAndTotals() {
        ErrandPlan plan = new ErrandPlan(1, "2026-12-01T18:00", 5);
        plan.addStop(3, "09:00", 5, 20);
        plan.addStop(1, "09:25", 8, 15);
        plan.addStop(2, "09:48", 0, 10);

        assertEquals(3, plan.getStopCount());
        assertEquals(13, plan.getTotalTravelMinutes());
        assertEquals(45, plan.getTotalTaskMinutes());
        assertEquals(3, plan.getStops()[0].getErrandId());
        assertEquals("09:25", plan.getStops()[1].getStartTime());

        plan.setFeasible(true);
        plan.setMessage("All errands fit before the deadline.");
        String text = plan.displayPlan();
        assertTrue(text.contains("Feasible : YES"));
        assertTrue(text.contains("errand 3"));
        assertTrue(text.contains("Total travel: 13 min"));
    }

    @Test
    void capacityIsEnforced() {
        ErrandPlan plan = new ErrandPlan(1, "2026-12-01T18:00", 1);
        plan.addStop(1, "09:00", 0, 10);
        assertThrows(ErrandPlanningException.class, () -> plan.addStop(2, "09:20", 0, 10));
    }

    @Test
    void invalidDeadlineIsRejected() {
        assertThrows(InvalidDataException.class,
                () -> new ErrandPlan(1, "tomorrow evening", 3));
    }

    @Test
    void priorityWeightsAreOrdered() {
        assertTrue(ErrandPriority.URGENT.getWeight() > ErrandPriority.HIGH.getWeight());
        assertTrue(ErrandPriority.HIGH.getWeight() > ErrandPriority.MEDIUM.getWeight());
        assertTrue(ErrandPriority.MEDIUM.getWeight() > ErrandPriority.LOW.getWeight());
        assertEquals(ErrandPriority.HIGH, ErrandPriority.fromText("high"));
    }

    @Test
    void errandValidatesItsFields() {
        Errand errand = new Errand(1, 1, "Collect parcel", ErrandPriority.HIGH,
                "Block C", 15, "09:00");
        assertFalse(errand.isCompleted());
        errand.markCompleted();
        assertTrue(errand.isCompleted());

        assertThrows(InvalidDataException.class,
                () -> new Errand(2, 1, " ", ErrandPriority.LOW, "Block A", 10, "09:00"));
        assertThrows(InvalidDataException.class,
                () -> new Errand(3, 1, "Print notes", ErrandPriority.LOW, "Block A", 0, "09:00"));
    }
}
