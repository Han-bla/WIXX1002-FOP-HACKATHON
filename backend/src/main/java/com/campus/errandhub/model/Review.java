package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.util.Validation;

/**
 * A review of one completed booking.
 *
 * <p>studentId, vendorId and serviceId are copied from the Booking so the
 * marketplace can compute vendor and service ratings without joining objects.</p>
 */
public class Review {

    private final int id;
    private final int bookingId;
    private final int studentId;
    private final int vendorId;
    private final int serviceId;
    private int rating;
    private String comment;

    public Review(int id, int bookingId, int studentId, int vendorId, int serviceId,
                  int rating, String comment) {
        if (id <= 0) {
            throw new InvalidDataException("review id must be greater than zero.");
        }
        if (bookingId <= 0) {
            throw new InvalidDataException("bookingId must be greater than zero.");
        }
        if (studentId <= 0) {
            throw new InvalidDataException("studentId must be greater than zero.");
        }
        if (vendorId <= 0) {
            throw new InvalidDataException("vendorId must be greater than zero.");
        }
        if (serviceId <= 0) {
            throw new InvalidDataException("serviceId must be greater than zero.");
        }
        this.id = id;
        this.bookingId = bookingId;
        this.studentId = studentId;
        this.vendorId = vendorId;
        this.serviceId = serviceId;
        this.rating = Validation.requireRange(rating, 1, 5, "rating");
        this.comment = comment == null ? "" : comment.trim();
    }

    public int getId() {
        return id;
    }

    public int getBookingId() {
        return bookingId;
    }

    public int getStudentId() {
        return studentId;
    }

    public int getVendorId() {
        return vendorId;
    }

    public int getServiceId() {
        return serviceId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = Validation.requireRange(rating, 1, 5, "rating");
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment == null ? "" : comment.trim();
    }

    @Override
    public String toString() {
        return "Review{id=" + id
                + ", bookingId=" + bookingId
                + ", vendorId=" + vendorId
                + ", serviceId=" + serviceId
                + ", rating=" + rating + "}";
    }
}
