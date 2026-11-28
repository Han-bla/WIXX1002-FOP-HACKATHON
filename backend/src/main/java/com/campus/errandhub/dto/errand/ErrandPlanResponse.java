package com.campus.errandhub.dto.errand;

/**
 * Result of POST /api/errands/plan.
 *
 * <p>{@code optimal} is always false: the scheduler is a transparent greedy
 * heuristic, not a proven globally optimal route solver.</p>
 */
public class ErrandPlanResponse {

    private final int studentId;
    private final String studentName;
    private final String startingLocation;
    private final String startTime;
    private final String deadline;
    private final boolean feasible;
    private final String feasibility;
    private final int slackMinutes;
    private final String estimatedCompletionTime;
    private final String estimatedCompletionDateTime;
    private final int totalTravelMinutes;
    private final int totalTaskMinutes;
    private final int totalWaitMinutes;
    private final int totalDurationMinutes;
    private final int stopCount;
    private final ErrandStopResponse[] stops;
    private final String[] warnings;
    private final String[] suggestions;
    private final String algorithm;
    private final boolean optimal;
    private final String message;
    private final String textSummary;

    public ErrandPlanResponse(int studentId, String studentName,
                              String startingLocation, String startTime,
                              String deadline, boolean feasible, String feasibility,
                              int slackMinutes, String estimatedCompletionTime,
                              String estimatedCompletionDateTime,
                              int totalTravelMinutes, int totalTaskMinutes,
                              int totalWaitMinutes, int totalDurationMinutes,
                              int stopCount, ErrandStopResponse[] stops,
                              String[] warnings, String[] suggestions,
                              String algorithm, boolean optimal, String message,
                              String textSummary) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.startingLocation = startingLocation;
        this.startTime = startTime;
        this.deadline = deadline;
        this.feasible = feasible;
        this.feasibility = feasibility;
        this.slackMinutes = slackMinutes;
        this.estimatedCompletionTime = estimatedCompletionTime;
        this.estimatedCompletionDateTime = estimatedCompletionDateTime;
        this.totalTravelMinutes = totalTravelMinutes;
        this.totalTaskMinutes = totalTaskMinutes;
        this.totalWaitMinutes = totalWaitMinutes;
        this.totalDurationMinutes = totalDurationMinutes;
        this.stopCount = stopCount;
        this.stops = stops;
        this.warnings = warnings;
        this.suggestions = suggestions;
        this.algorithm = algorithm;
        this.optimal = optimal;
        this.message = message;
        this.textSummary = textSummary;
    }

    public int getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getStartingLocation() {
        return startingLocation;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getDeadline() {
        return deadline;
    }

    public boolean isFeasible() {
        return feasible;
    }

    public String getFeasibility() {
        return feasibility;
    }

    public int getSlackMinutes() {
        return slackMinutes;
    }

    public String getEstimatedCompletionTime() {
        return estimatedCompletionTime;
    }

    public String getEstimatedCompletionDateTime() {
        return estimatedCompletionDateTime;
    }

    public int getTotalTravelMinutes() {
        return totalTravelMinutes;
    }

    public int getTotalTaskMinutes() {
        return totalTaskMinutes;
    }

    public int getTotalWaitMinutes() {
        return totalWaitMinutes;
    }

    public int getTotalDurationMinutes() {
        return totalDurationMinutes;
    }

    public int getStopCount() {
        return stopCount;
    }

    public ErrandStopResponse[] getStops() {
        return stops;
    }

    public String[] getWarnings() {
        return warnings;
    }

    public String[] getSuggestions() {
        return suggestions;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public boolean isOptimal() {
        return optimal;
    }

    public String getMessage() {
        return message;
    }

    public String getTextSummary() {
        return textSummary;
    }
}
