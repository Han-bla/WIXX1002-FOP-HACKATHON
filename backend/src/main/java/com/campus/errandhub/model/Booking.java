package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.util.Validation;

import java.util.Locale;

/**
 * One student booking one service.
 *
 * <p>vendorId is copied from the service at creation time. That lets the vendor
 * dashboard answer "my bookings" with a single array scan instead of looking up
 * every service first.</p>
 */
public class Booking {

    private final int id;
    private final int studentId;
    private final int serviceId;
    private final int vendorId;
    private String scheduledDate;
    private String scheduledTime;
    private String notes;
    private BookingStatus status;
    private final double totalPrice;

    public Booking(int id, int studentId, int serviceId, int vendorId,
                   String scheduledDate, String scheduledTime, String notes,
                   double totalPrice) {
        if (id <= 0) {
            throw new InvalidDataException("booking id must be greater than zero.");
        }
        if (studentId <= 0) {
            throw new InvalidDataException("studentId must be greater than zero.");
        }
        if (serviceId <= 0) {
            throw new InvalidDataException("serviceId must be greater than zero.");
        }
        if (vendorId <= 0) {
            throw new InvalidDataException("vendorId must be greater than zero.");
        }
        this.id = id;
        this.studentId = studentId;
        this.serviceId = serviceId;
        this.vendorId = vendorId;
        this.scheduledDate = Validation.requireDate(scheduledDate, "scheduledDate");
        this.scheduledTime = Validation.requireTime(scheduledTime, "scheduledTime");
        this.notes = notes == null ? "" : notes.trim();
        this.totalPrice = Validation.requireNonNegative(totalPrice, "totalPrice");
        this.status = BookingStatus.PENDING;
    }

    /**
     * Applies a status change only if the transition is legal.
     * The rule table lives in BookingStatus.
     */
    public void changeStatus(BookingStatus nextStatus) {
        if (nextStatus == null) {
            throw new InvalidDataException("next status is required.");
        }
        if (!status.canTransitionTo(nextStatus)) {
            throw new InvalidDataException("Booking " + id + " cannot move from "
                    + status + " to " + nextStatus + ".");
        }
        this.status = nextStatus;
    }

    /**
     * Restores the status read from bookings.txt. FileManager uses this instead
     * of replaying every transition; the value itself is still validated.
     */
    public void restoreStatus(BookingStatus status) {
        if (status == null) {
            throw new InvalidDataException("status is required.");
        }
        this.status = status;
    }

    /** A booking can only be moved while it is still PENDING. */
    public void reschedule(String scheduledDate, String scheduledTime) {
        if (status != BookingStatus.PENDING) {
            throw new InvalidDataException("Only PENDING bookings can be rescheduled.");
        }
        this.scheduledDate = Validation.requireDate(scheduledDate, "scheduledDate");
        this.scheduledTime = Validation.requireTime(scheduledTime, "scheduledTime");
    }

    public int getId() {
        return id;
    }

    public int getStudentId() {
        return studentId;
    }

    public int getServiceId() {
        return serviceId;
    }

    public int getVendorId() {
        return vendorId;
    }

    public String getScheduledDate() {
        return scheduledDate;
    }

    public String getScheduledTime() {
        return scheduledTime;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes.trim();
    }

    public BookingStatus getStatus() {
        return status;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    @Override
    public String toString() {
        return "Booking{id=" + id
                + ", studentId=" + studentId
                + ", serviceId=" + serviceId
                + ", vendorId=" + vendorId
                + ", when=" + scheduledDate + " " + scheduledTime
                + ", status=" + status
                + ", total=" + String.format(Locale.ROOT, "%.2f", totalPrice) + "}";
    }
}
