package com.campus.errandhub.dto.booking;

import jakarta.validation.constraints.NotBlank;

/**
 * Body for PATCH /api/bookings/{id}/status.
 * The value is parsed and checked against the lifecycle table in Java.
 */
public class UpdateBookingStatusRequest {

    @NotBlank(message = "status is required.")
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
