package com.campus.errandhub.dto.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Body for POST /api/bookings.
 *
 * <p>There is deliberately no studentId and no totalPrice here. The server
 * takes the student from the token and copies the price from the service
 * listing, so a client cannot book on someone else's behalf or pay any price
 * it chooses.</p>
 */
public class CreateBookingRequest {

    @NotNull(message = "serviceId is required.")
    @Positive(message = "serviceId must be greater than zero.")
    private Integer serviceId;

    @NotBlank(message = "scheduledDate is required.")
    private String scheduledDate;

    @NotBlank(message = "scheduledTime is required.")
    private String scheduledTime;

    @Size(max = 500, message = "notes must be at most 500 characters.")
    private String notes;

    public Integer getServiceId() {
        return serviceId;
    }

    public void setServiceId(Integer serviceId) {
        this.serviceId = serviceId;
    }

    public String getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(String scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public String getScheduledTime() {
        return scheduledTime;
    }

    public void setScheduledTime(String scheduledTime) {
        this.scheduledTime = scheduledTime;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
