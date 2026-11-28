package com.campus.errandhub.dto.booking;

import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;

/**
 * JSON shape of one booking. "nextStatuses" lists the moves the requesting user
 * is allowed to make right now. The server still re-checks every move, so this
 * field is a UI convenience, never an authorization decision.
 */
public class BookingResponse {

    private final int id;
    private final int studentId;
    private final String studentName;
    private final int serviceId;
    private final String serviceTitle;
    private final int vendorId;
    private final String vendorName;
    private final String scheduledDate;
    private final String scheduledTime;
    private final String notes;
    private final String status;
    private final double totalPrice;
    private final String[] nextStatuses;

    private BookingResponse(int id, int studentId, String studentName, int serviceId,
                            String serviceTitle, int vendorId, String vendorName,
                            String scheduledDate, String scheduledTime, String notes,
                            String status, double totalPrice, String[] nextStatuses) {
        this.id = id;
        this.studentId = studentId;
        this.studentName = studentName;
        this.serviceId = serviceId;
        this.serviceTitle = serviceTitle;
        this.vendorId = vendorId;
        this.vendorName = vendorName;
        this.scheduledDate = scheduledDate;
        this.scheduledTime = scheduledTime;
        this.notes = notes;
        this.status = status;
        this.totalPrice = totalPrice;
        this.nextStatuses = nextStatuses;
    }

    public static BookingResponse from(Booking booking, ServiceListing service,
                                       User student, User vendor, String[] nextStatuses) {
        String studentName = student == null ? "Unknown student" : student.getFullName();
        String serviceTitle = service == null ? "Deleted service" : service.getTitle();
        String vendorName;
        if (vendor instanceof Vendor) {
            vendorName = ((Vendor) vendor).getBusinessName();
        } else if (vendor != null) {
            vendorName = vendor.getFullName();
        } else {
            vendorName = "Unknown vendor";
        }
        return new BookingResponse(
                booking.getId(),
                booking.getStudentId(),
                studentName,
                booking.getServiceId(),
                serviceTitle,
                booking.getVendorId(),
                vendorName,
                booking.getScheduledDate(),
                booking.getScheduledTime(),
                booking.getNotes(),
                booking.getStatus().name(),
                booking.getTotalPrice(),
                nextStatuses);
    }

    public int getId() {
        return id;
    }

    public int getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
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

    public String getScheduledDate() {
        return scheduledDate;
    }

    public String getScheduledTime() {
        return scheduledTime;
    }

    public String getNotes() {
        return notes;
    }

    public String getStatus() {
        return status;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public String[] getNextStatuses() {
        return nextStatuses;
    }
}
