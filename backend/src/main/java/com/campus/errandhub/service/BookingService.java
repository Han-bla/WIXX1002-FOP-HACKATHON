package com.campus.errandhub.service;

import com.campus.errandhub.dto.booking.BookingListResponse;
import com.campus.errandhub.dto.booking.BookingResponse;
import com.campus.errandhub.dto.booking.CreateBookingRequest;
import com.campus.errandhub.exception.AccessDeniedException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ServiceNotFoundException;
import com.campus.errandhub.exception.ServiceUnavailableException;
import com.campus.errandhub.exception.UserNotFoundException;
import com.campus.errandhub.manager.BookingManager;
import com.campus.errandhub.manager.ServiceManager;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import com.campus.errandhub.model.ServiceListing;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.util.Validation;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Booking rules:
 *
 * <ul>
 *   <li>only a STUDENT creates a booking, and the student id comes from the token;</li>
 *   <li>the price is copied from the service, never from the request;</li>
 *   <li>the service must be available, the vendor active/approved, and the time
 *       inside the opening hours;</li>
 *   <li>students may only cancel their own booking;</li>
 *   <li>vendors may only move bookings that belong to their own services;</li>
 *   <li>the lifecycle table in BookingStatus rejects every illegal jump.</li>
 * </ul>
 */
@Service
public class BookingService {

    private final BookingManager bookingManager;
    private final ServiceManager serviceManager;
    private final UserManager userManager;
    private final AuthenticationService authenticationService;

    public BookingService(BookingManager bookingManager,
                          ServiceManager serviceManager,
                          UserManager userManager,
                          AuthenticationService authenticationService) {
        this.bookingManager = bookingManager;
        this.serviceManager = serviceManager;
        this.userManager = userManager;
        this.authenticationService = authenticationService;
    }

    public BookingResponse create(User actor, CreateBookingRequest request) {
        authenticationService.requireRole(actor, "STUDENT");
        if (request == null) {
            throw new InvalidDataException("booking body is required.");
        }
        if (request.getServiceId() == null) {
            throw new InvalidDataException("serviceId is required.");
        }

        ServiceListing service = serviceManager.findById(request.getServiceId());
        if (!service.isAvailable()) {
            throw new ServiceUnavailableException("This service is currently unavailable.");
        }

        Vendor vendor = requireBookableVendor(service.getVendorId());

        String date = Validation.requireDate(request.getScheduledDate(), "scheduledDate");
        String time = Validation.requireTime(request.getScheduledTime(), "scheduledTime");
        LocalDate bookingDate = LocalDate.parse(date);
        LocalDate today = LocalDate.now();

        if (bookingDate.isBefore(today)) {
            throw new InvalidDataException("scheduledDate must not be in the past.");
        }
        if (bookingDate.isEqual(today) && LocalTime.parse(time).isBefore(LocalTime.now())) {
            throw new InvalidDataException("scheduledTime must not be in the past.");
        }

        int start = Validation.minutesOfDay(time, "scheduledTime");
        int end = start + service.getDurationMinutes();
        if (!service.isOpenDuring(start, end)) {
            throw new ServiceUnavailableException(
                    "The requested time is outside the service's opening hours ("
                            + service.getOpeningHoursText()
                            + ") or the service cannot finish before closing.");
        }

        Booking[] existing = bookingManager.findByStudent(actor.getId());
        for (int i = 0; i < existing.length; i++) {
            Booking other = existing[i];
            if (other.getServiceId() == service.getId()
                    && other.getScheduledDate().equals(date)
                    && other.getScheduledTime().equals(time)
                    && !other.getStatus().isFinal()) {
                throw new InvalidDataException(
                        "You already have an active booking for this service at that time.");
            }
        }

        String notes = request.getNotes() == null ? "" : request.getNotes();
        Booking booking = bookingManager.createBooking(
                actor.getId(),
                service.getId(),
                vendor.getId(),
                date,
                time,
                notes,
                service.getPrice());
        return toResponse(booking, actor);
    }

    /** A student sees only their own bookings; an admin may see anyone's. */
    public BookingListResponse findByStudent(User actor, int studentId) {
        if (!"ADMIN".equals(actor.getRole())) {
            authenticationService.requireRole(actor, "STUDENT");
            if (actor.getId() != studentId) {
                throw new AccessDeniedException("You can only view your own bookings.");
            }
        }
        User target = userManager.findById(studentId);
        if (!"STUDENT".equals(target.getRole())) {
            throw new InvalidDataException("User " + studentId + " is not a student.");
        }

        Booking[] bookings = bookingManager.findByStudent(studentId);
        BookingResponse[] responses = new BookingResponse[bookings.length];
        for (int i = 0; i < bookings.length; i++) {
            responses[i] = toResponse(bookings[i], actor);
        }
        return new BookingListResponse(responses.length, responses);
    }

    /** A vendor sees only bookings for its own services; an admin may see anyone's. */
    public BookingListResponse findByVendor(User actor, int vendorId) {
        if (!"ADMIN".equals(actor.getRole())) {
            authenticationService.requireRole(actor, "VENDOR");
            if (actor.getId() != vendorId) {
                throw new AccessDeniedException(
                        "You can only view bookings for your own services.");
            }
        }
        User target = userManager.findById(vendorId);
        if (!"VENDOR".equals(target.getRole())) {
            throw new InvalidDataException("User " + vendorId + " is not a vendor.");
        }

        Booking[] bookings = bookingManager.findByVendor(vendorId);
        BookingResponse[] responses = new BookingResponse[bookings.length];
        for (int i = 0; i < bookings.length; i++) {
            responses[i] = toResponse(bookings[i], actor);
        }
        return new BookingListResponse(responses.length, responses);
    }

    /**
     * One endpoint covers accept, reject, start, ready, complete and cancel.
     * The role check decides WHO may ask; BookingStatus decides WHETHER the move
     * is legal.
     */
    public BookingResponse updateStatus(User actor, int bookingId, String statusText) {
        Booking booking = bookingManager.findById(bookingId);
        BookingStatus target = BookingStatus.fromText(statusText);

        if (!canActorSetStatus(actor, booking, target)) {
            throw new AccessDeniedException(accessDeniedMessage(actor, booking, target));
        }

        bookingManager.updateStatus(bookingId, target);
        return toResponse(booking, actor);
    }

    private Vendor requireBookableVendor(int vendorId) {
        User user;
        try {
            user = userManager.findById(vendorId);
        } catch (UserNotFoundException ex) {
            throw new ServiceUnavailableException(
                    "The vendor for this service no longer exists.");
        }
        if (!(user instanceof Vendor)) {
            throw new ServiceUnavailableException(
                    "The vendor account for this service is invalid.");
        }
        Vendor vendor = (Vendor) user;
        if (!vendor.isActive()) {
            throw new ServiceUnavailableException("This vendor account is inactive.");
        }
        if (!vendor.isApproved()) {
            throw new ServiceUnavailableException("This vendor is not approved yet.");
        }
        return vendor;
    }

    private boolean canActorSetStatus(User actor, Booking booking, BookingStatus target) {
        if ("ADMIN".equals(actor.getRole())) {
            return true;
        }
        if ("STUDENT".equals(actor.getRole())) {
            return booking.getStudentId() == actor.getId()
                    && target == BookingStatus.CANCELLED;
        }
        if ("VENDOR".equals(actor.getRole())) {
            return booking.getVendorId() == actor.getId()
                    && target != BookingStatus.PENDING;
        }
        return false;
    }

    private String accessDeniedMessage(User actor, Booking booking, BookingStatus target) {
        if ("STUDENT".equals(actor.getRole())) {
            if (booking.getStudentId() != actor.getId()) {
                return "You can only change your own bookings.";
            }
            return "Students can only cancel a booking.";
        }
        if ("VENDOR".equals(actor.getRole())) {
            if (booking.getVendorId() != actor.getId()) {
                return "You can only change bookings for your own services.";
            }
            return "A vendor cannot set the status to " + target + ".";
        }
        return "Your role cannot change this booking.";
    }

    private BookingResponse toResponse(Booking booking, User actor) {
        ServiceListing service = null;
        try {
            service = serviceManager.findById(booking.getServiceId());
        } catch (ServiceNotFoundException ex) {
            // The booking history stays readable if a listing was hard-deleted.
        }

        User student = null;
        try {
            student = userManager.findById(booking.getStudentId());
        } catch (UserNotFoundException ex) {
            // Keep the booking visible even if the account was removed.
        }

        User vendor = null;
        try {
            vendor = userManager.findById(booking.getVendorId());
        } catch (UserNotFoundException ex) {
            // Same as above.
        }

        return BookingResponse.from(booking, service, student, vendor,
                nextStatuses(actor, booking));
    }

    private String[] nextStatuses(User actor, Booking booking) {
        BookingStatus[] all = BookingStatus.values();
        BookingStatus[] buffer = new BookingStatus[all.length];
        int count = 0;
        for (int i = 0; i < all.length; i++) {
            if (booking.getStatus().canTransitionTo(all[i])
                    && canActorSetStatus(actor, booking, all[i])) {
                buffer[count] = all[i];
                count++;
            }
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = buffer[i].name();
        }
        return result;
    }
}
