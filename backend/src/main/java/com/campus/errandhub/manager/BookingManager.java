package com.campus.errandhub.manager;

import com.campus.errandhub.exception.BookingNotFoundException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import com.campus.errandhub.storage.FileManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Stores bookings in a plain Booking[] array plus a counter.
 * Status changes are delegated to Booking.changeStatus, which owns the rule.
 */
@Service
public class BookingManager {

    public static final int MAX_BOOKINGS = 500;

    private final Booking[] bookings = new Booking[MAX_BOOKINGS];
    private int bookingCount = 0;
    private int nextBookingId = 1;
    private final FileManager fileManager;

    /** Used by unit tests that do not need persistence. */
    public BookingManager() {
        this.fileManager = null;
    }

    @Autowired
    public BookingManager(FileManager fileManager) {
        this.fileManager = fileManager;
    }

    public Booking createBooking(int studentId, int serviceId, int vendorId,
                                 String scheduledDate, String scheduledTime,
                                 String notes, double totalPrice) {
        ensureCapacity();
        int id = nextBookingId;
        Booking booking = new Booking(id, studentId, serviceId, vendorId,
                scheduledDate, scheduledTime, notes, totalPrice);
        bookings[bookingCount] = booking;
        bookingCount++;
        nextBookingId++;
        saveBookings();
        return booking;
    }

    public Booking findById(int id) {
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getId() == id) {
                return bookings[i];
            }
        }
        throw new BookingNotFoundException("No booking found with id " + id + ".");
    }

    public Booking[] findByStudent(int studentId) {
        return filterByStudent(studentId);
    }

    public Booking[] findByVendor(int vendorId) {
        return filterByVendor(vendorId);
    }

    public Booking[] findByService(int serviceId) {
        int matches = 0;
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getServiceId() == serviceId) {
                matches++;
            }
        }
        Booking[] result = new Booking[matches];
        int index = 0;
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getServiceId() == serviceId) {
                result[index] = bookings[i];
                index++;
            }
        }
        return result;
    }

    /** Used before a hard delete: a service with history must only be deactivated. */
    public int countByService(int serviceId) {
        int count = 0;
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getServiceId() == serviceId) {
                count++;
            }
        }
        return count;
    }

    public void updateStatus(int bookingId, BookingStatus nextStatus) {
        findById(bookingId).changeStatus(nextStatus);
        saveBookings();
    }

    /** Persists direct edits such as rescheduling. */
    public void saveAll() {
        saveBookings();
    }

    public int getBookingCount() {
        return bookingCount;
    }

    public int getNextBookingId() {
        return nextBookingId;
    }

    /** Used by FileManager in Phase 4. */
    public void addLoadedBooking(Booking booking) {
        if (booking == null) {
            throw new InvalidDataException("booking must not be null.");
        }
        ensureCapacity();
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getId() == booking.getId()) {
                throw new InvalidDataException("Duplicate booking id " + booking.getId() + ".");
            }
        }
        bookings[bookingCount] = booking;
        bookingCount++;
        if (booking.getId() >= nextBookingId) {
            nextBookingId = booking.getId() + 1;
        }
    }

    private Booking[] filterByStudent(int studentId) {
        int matches = 0;
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getStudentId() == studentId) {
                matches++;
            }
        }
        Booking[] result = new Booking[matches];
        int index = 0;
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getStudentId() == studentId) {
                result[index] = bookings[i];
                index++;
            }
        }
        return result;
    }

    private Booking[] filterByVendor(int vendorId) {
        int matches = 0;
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getVendorId() == vendorId) {
                matches++;
            }
        }
        Booking[] result = new Booking[matches];
        int index = 0;
        for (int i = 0; i < bookingCount; i++) {
            if (bookings[i].getVendorId() == vendorId) {
                result[index] = bookings[i];
                index++;
            }
        }
        return result;
    }

    private void ensureCapacity() {
        if (bookingCount >= bookings.length) {
            throw new InvalidDataException("Booking storage is full (maximum " + MAX_BOOKINGS + " bookings).");
        }
    }

    private void saveBookings() {
        if (fileManager != null) {
            fileManager.saveBookings(bookings, bookingCount);
        }
    }
}
