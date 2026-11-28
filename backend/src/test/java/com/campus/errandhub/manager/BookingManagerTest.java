package com.campus.errandhub.manager;

import com.campus.errandhub.exception.BookingNotFoundException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingManagerTest {

    private BookingManager manager;

    @BeforeEach
    void setUp() {
        manager = new BookingManager();
    }

    private Booking newBooking(int studentId, int vendorId) {
        return manager.createBooking(studentId, 1, vendorId,
                "2026-12-01", "10:00", "Please handle with care", 5.00);
    }

    @Test
    void newBookingStartsPending() {
        Booking booking = newBooking(1, 7);
        assertEquals(1, booking.getId());
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertEquals(1, manager.getBookingCount());
    }

    @Test
    void statusFollowsAllowedTransitions() {
        Booking booking = newBooking(1, 7);

        manager.updateStatus(booking.getId(), BookingStatus.ACCEPTED);
        assertEquals(BookingStatus.ACCEPTED, booking.getStatus());

        manager.updateStatus(booking.getId(), BookingStatus.IN_PROGRESS);
        assertEquals(BookingStatus.IN_PROGRESS, booking.getStatus());

        manager.updateStatus(booking.getId(), BookingStatus.READY_FOR_COLLECTION);
        assertEquals(BookingStatus.READY_FOR_COLLECTION, booking.getStatus());

        manager.updateStatus(booking.getId(), BookingStatus.COMPLETED);
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
    }

    @Test
    void completedBookingCannotReturnToPending() {
        Booking booking = newBooking(1, 7);
        manager.updateStatus(booking.getId(), BookingStatus.ACCEPTED);
        manager.updateStatus(booking.getId(), BookingStatus.IN_PROGRESS);
        manager.updateStatus(booking.getId(), BookingStatus.READY_FOR_COLLECTION);
        manager.updateStatus(booking.getId(), BookingStatus.COMPLETED);

        assertThrows(InvalidDataException.class,
                () -> manager.updateStatus(booking.getId(), BookingStatus.PENDING));
    }

    @Test
    void pendingBookingCanBeRejectedOrCancelled() {
        Booking rejected = newBooking(1, 7);
        manager.updateStatus(rejected.getId(), BookingStatus.REJECTED);
        assertEquals(BookingStatus.REJECTED, rejected.getStatus());

        Booking cancelled = newBooking(2, 7);
        manager.updateStatus(cancelled.getId(), BookingStatus.CANCELLED);
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    void findsBookingsByStudentVendorAndService() {
        newBooking(1, 7);
        newBooking(1, 8);
        newBooking(2, 7);

        assertEquals(2, manager.findByStudent(1).length);
        assertEquals(1, manager.findByStudent(2).length);
        assertEquals(2, manager.findByVendor(7).length);
        assertEquals(1, manager.findByVendor(8).length);
        assertEquals(3, manager.findByService(1).length);
    }

    @Test
    void missingBookingThrows() {
        assertThrows(BookingNotFoundException.class, () -> manager.findById(404));
    }

    @Test
    void onlyPendingBookingsCanBeRescheduled() {
        Booking booking = newBooking(1, 7);
        booking.reschedule("2026-12-02", "11:30");
        assertEquals("2026-12-02", booking.getScheduledDate());
        assertEquals("11:30", booking.getScheduledTime());

        manager.updateStatus(booking.getId(), BookingStatus.ACCEPTED);
        assertThrows(InvalidDataException.class,
                () -> booking.reschedule("2026-12-03", "12:00"));
    }
}
