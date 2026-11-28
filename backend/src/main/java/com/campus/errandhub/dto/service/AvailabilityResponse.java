package com.campus.errandhub.dto.service;

/**
 * Result of GET /api/services/{id}/availability. "available" is the vendor's
 * on/off switch; "openAtRequestedTime" is the opening-hours check.
 */
public class AvailabilityResponse {

    private final int serviceId;
    private final boolean available;
    private final boolean openAtRequestedTime;
    private final String requestedTime;
    private final String openingHours;
    private final String message;

    public AvailabilityResponse(int serviceId, boolean available,
                                boolean openAtRequestedTime, String requestedTime,
                                String openingHours, String message) {
        this.serviceId = serviceId;
        this.available = available;
        this.openAtRequestedTime = openAtRequestedTime;
        this.requestedTime = requestedTime;
        this.openingHours = openingHours;
        this.message = message;
    }

    public int getServiceId() {
        return serviceId;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isOpenAtRequestedTime() {
        return openAtRequestedTime;
    }

    public String getRequestedTime() {
        return requestedTime;
    }

    public String getOpeningHours() {
        return openingHours;
    }

    public String getMessage() {
        return message;
    }
}
