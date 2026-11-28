package com.campus.errandhub.model;

import com.campus.errandhub.exception.ErrandPlanningException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.util.Validation;

/**
 * The ordered itinerary produced by the Smart Errand Assistant.
 *
 * <p>This class owns a plain array of PlannedStop objects and a separate
 * stopCount counter. It never uses a List. The plan stores errand IDs, not
 * Errand objects, so it stays a lightweight, serialisable result.</p>
 */
public class ErrandPlan {

    private final int studentId;
    private final String deadline;
    private final PlannedStop[] stops;
    private int stopCount;
    private boolean feasible;
    private String message;

    public ErrandPlan(int studentId, String deadline, int maxStops) {
        if (studentId <= 0) {
            throw new InvalidDataException("studentId must be greater than zero.");
        }
        if (maxStops <= 0) {
            throw new InvalidDataException("maxStops must be greater than zero.");
        }
        this.studentId = studentId;
        this.deadline = Validation.requireDateTime(deadline, "deadline");
        this.stops = new PlannedStop[maxStops];
        this.stopCount = 0;
        this.feasible = false;
        this.message = "";
    }

    /** Appends the next stop in visiting order. */
    public void addStop(int errandId, String startTime, int travelMinutes, int durationMinutes) {
        if (stopCount >= stops.length) {
            throw new ErrandPlanningException("Plan capacity of " + stops.length + " stops is full.");
        }
        stops[stopCount] = new PlannedStop(errandId, startTime, travelMinutes, durationMinutes);
        stopCount++;
    }

    /** Returns a trimmed copy so callers cannot corrupt the internal array. */
    public PlannedStop[] getStops() {
        PlannedStop[] copy = new PlannedStop[stopCount];
        for (int i = 0; i < stopCount; i++) {
            copy[i] = stops[i];
        }
        return copy;
    }

    public int getStopCount() {
        return stopCount;
    }

    public int getStudentId() {
        return studentId;
    }

    public String getDeadline() {
        return deadline;
    }

    public boolean isFeasible() {
        return feasible;
    }

    public void setFeasible(boolean feasible) {
        this.feasible = feasible;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message == null ? "" : message.trim();
    }

    public int getTotalTravelMinutes() {
        int total = 0;
        for (int i = 0; i < stopCount; i++) {
            total += stops[i].getTravelMinutes();
        }
        return total;
    }

    public int getTotalTaskMinutes() {
        int total = 0;
        for (int i = 0; i < stopCount; i++) {
            total += stops[i].getDurationMinutes();
        }
        return total;
    }

    public String displayPlan() {
        String nl = System.lineSeparator();
        StringBuilder text = new StringBuilder();
        text.append("=== Errand Plan for Student ").append(studentId).append(" ===").append(nl);
        text.append("Deadline : ").append(deadline).append(nl);
        text.append("Feasible : ").append(feasible ? "YES" : "NO").append(nl);
        for (int i = 0; i < stopCount; i++) {
            PlannedStop stop = stops[i];
            text.append(i + 1).append(". errand ").append(stop.getErrandId())
                    .append(" | start ").append(stop.getStartTime())
                    .append(" | travel ").append(stop.getTravelMinutes()).append(" min")
                    .append(" | task ").append(stop.getDurationMinutes()).append(" min")
                    .append(nl);
        }
        text.append("Total travel: ").append(getTotalTravelMinutes()).append(" min").append(nl);
        text.append("Total task  : ").append(getTotalTaskMinutes()).append(" min").append(nl);
        if (!message.isEmpty()) {
            text.append("Note: ").append(message).append(nl);
        }
        return text.toString();
    }

    /**
     * One stop in the itinerary. Static nested class: it does not need a
     * reference to the outer ErrandPlan.
     */
    public static class PlannedStop {

        private final int errandId;
        private final String startTime;
        private final int travelMinutes;
        private final int durationMinutes;

        public PlannedStop(int errandId, String startTime, int travelMinutes, int durationMinutes) {
            if (errandId <= 0) {
                throw new InvalidDataException("errandId must be greater than zero.");
            }
            this.errandId = errandId;
            this.startTime = Validation.requireTime(startTime, "startTime");
            this.travelMinutes = Validation.requireNonNegative(travelMinutes, "travelMinutes");
            this.durationMinutes = Validation.requirePositive(durationMinutes, "durationMinutes");
        }

        public int getErrandId() {
            return errandId;
        }

        public String getStartTime() {
            return startTime;
        }

        public int getTravelMinutes() {
            return travelMinutes;
        }

        public int getDurationMinutes() {
            return durationMinutes;
        }
    }
}
