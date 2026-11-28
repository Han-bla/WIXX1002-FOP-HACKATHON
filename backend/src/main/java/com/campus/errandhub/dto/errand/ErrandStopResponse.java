package com.campus.errandhub.dto.errand;

/**
 * One stop in the recommended errand sequence.
 *
 * <p>Times are on the plan date (the deadline's date). A time after midnight is
 * shown with a "(+1 day)" suffix, and the plan is marked infeasible because the
 * MVP supports same-day opening hours only.</p>
 */
public class ErrandStopResponse {

    private final int order;
    private final int errandId;
    private final String errandName;
    private final String category;
    private final String priority;
    private final String preferredCompletionTime;
    private final int serviceId;
    private final String serviceTitle;
    private final int vendorId;
    private final String vendorName;
    private final String providerType;
    private final String location;
    private final String openTime;
    private final String closeTime;
    private final String openingHours;
    private final int travelMinutes;
    private final String travelFrom;
    private final String arrivalTime;
    private final int waitMinutes;
    private final String startTime;
    private final int taskDurationMinutes;
    private final String completionTime;
    private final int slackMinutes;
    private final boolean withinPreferredTime;
    private final boolean withinOpeningHours;
    private final String status;
    private final String[] warnings;

    public ErrandStopResponse(int order, int errandId, String errandName,
                              String category, String priority,
                              String preferredCompletionTime, int serviceId,
                              String serviceTitle, int vendorId, String vendorName,
                              String providerType, String location,
                              String openTime, String closeTime, String openingHours,
                              int travelMinutes, String travelFrom, String arrivalTime,
                              int waitMinutes, String startTime, int taskDurationMinutes,
                              String completionTime, int slackMinutes,
                              boolean withinPreferredTime, boolean withinOpeningHours,
                              String status, String[] warnings) {
        this.order = order;
        this.errandId = errandId;
        this.errandName = errandName;
        this.category = category;
        this.priority = priority;
        this.preferredCompletionTime = preferredCompletionTime;
        this.serviceId = serviceId;
        this.serviceTitle = serviceTitle;
        this.vendorId = vendorId;
        this.vendorName = vendorName;
        this.providerType = providerType;
        this.location = location;
        this.openTime = openTime;
        this.closeTime = closeTime;
        this.openingHours = openingHours;
        this.travelMinutes = travelMinutes;
        this.travelFrom = travelFrom;
        this.arrivalTime = arrivalTime;
        this.waitMinutes = waitMinutes;
        this.startTime = startTime;
        this.taskDurationMinutes = taskDurationMinutes;
        this.completionTime = completionTime;
        this.slackMinutes = slackMinutes;
        this.withinPreferredTime = withinPreferredTime;
        this.withinOpeningHours = withinOpeningHours;
        this.status = status;
        this.warnings = warnings;
    }

    public int getOrder() {
        return order;
    }

    public int getErrandId() {
        return errandId;
    }

    public String getErrandName() {
        return errandName;
    }

    public String getCategory() {
        return category;
    }

    public String getPriority() {
        return priority;
    }

    public String getPreferredCompletionTime() {
        return preferredCompletionTime;
    }

    public int getServiceId() {
        return serviceId;
    }

    public String getServiceTitle() {
        return serviceTitle;
    }

    public int getVendorId() {
        return vendorId;
    }

    public String getVendorName() {
        return vendorName;
    }

    public String getProviderType() {
        return providerType;
    }

    public String getLocation() {
        return location;
    }

    public String getOpenTime() {
        return openTime;
    }

    public String getCloseTime() {
        return closeTime;
    }

    public String getOpeningHours() {
        return openingHours;
    }

    public int getTravelMinutes() {
        return travelMinutes;
    }

    public String getTravelFrom() {
        return travelFrom;
    }

    public String getArrivalTime() {
        return arrivalTime;
    }

    public int getWaitMinutes() {
        return waitMinutes;
    }

    public String getStartTime() {
        return startTime;
    }

    public int getTaskDurationMinutes() {
        return taskDurationMinutes;
    }

    public String getCompletionTime() {
        return completionTime;
    }

    public int getSlackMinutes() {
        return slackMinutes;
    }

    public boolean isWithinPreferredTime() {
        return withinPreferredTime;
    }

    public boolean isWithinOpeningHours() {
        return withinOpeningHours;
    }

    public String getStatus() {
        return status;
    }

    public String[] getWarnings() {
        return warnings;
    }
}
