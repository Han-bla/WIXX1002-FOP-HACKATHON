package com.campus.errandhub.manager;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ReviewNotFoundException;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import com.campus.errandhub.model.Review;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewManagerTest {

    private BookingManager bookingManager;
    private ReviewManager reviewManager;

    @BeforeEach
    void setUp() {
        bookingManager = new BookingManager();
        reviewManager = new ReviewManager();
    }

    private Booking booking(BookingStatus finalStatus) {
        Booking booking = bookingManager.createBooking(1, 1, 7,
                "2026-12-01", "10:00", "", 5.00);
        if (finalStatus == BookingStatus.COMPLETED) {
            booking.changeStatus(BookingStatus.ACCEPTED);
            booking.changeStatus(BookingStatus.IN_PROGRESS);
            booking.changeStatus(BookingStatus.READY_FOR_COLLECTION);
            booking.changeStatus(BookingStatus.COMPLETED);
        }
        return booking;
    }

    @Test
    void pendingBookingCannotBeReviewed() {
        Booking pending = booking(BookingStatus.PENDING);
        assertThrows(InvalidDataException.class,
                () -> reviewManager.addReview(pending, 5, "Great"));
    }

    @Test
    void completedBookingCanBeReviewedOnlyOnce() {
        Booking completed = booking(BookingStatus.COMPLETED);
        Review review = reviewManager.addReview(completed, 5, "Fast and friendly");

        assertEquals(1, review.getId());
        assertEquals(5, review.getRating());
        assertEquals(1, reviewManager.getReviewCount());
        assertTrue(reviewManager.hasReviewForBooking(completed.getId()));

        assertThrows(InvalidDataException.class,
                () -> reviewManager.addReview(completed, 4, "Second review"));
    }

    @Test
    void averageRatingForVendor() {
        Booking first = booking(BookingStatus.COMPLETED);
        reviewManager.addReview(first, 5, "Excellent");

        Booking second = bookingManager.createBooking(2, 2, 7,
                "2026-12-02", "11:00", "", 3.00);
        second.changeStatus(BookingStatus.ACCEPTED);
        second.changeStatus(BookingStatus.IN_PROGRESS);
        second.changeStatus(BookingStatus.READY_FOR_COLLECTION);
        second.changeStatus(BookingStatus.COMPLETED);
        reviewManager.addReview(second, 3, "Okay");

        assertEquals(4.0, reviewManager.getAverageRatingForVendor(7), 0.0001);
        assertEquals(0.0, reviewManager.getAverageRatingForVendor(99), 0.0001);
    }

    @Test
    void ratingOutsideOneToFiveIsRejected() {
        Booking completed = booking(BookingStatus.COMPLETED);
        assertThrows(InvalidDataException.class,
                () -> reviewManager.addReview(completed, 6, "Too generous"));
    }

    @Test
    void missingReviewThrows() {
        assertThrows(ReviewNotFoundException.class, () -> reviewManager.findByBooking(123));
    }
}
