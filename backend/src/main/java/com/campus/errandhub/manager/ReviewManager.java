package com.campus.errandhub.manager;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.ReviewNotFoundException;
import com.campus.errandhub.model.Booking;
import com.campus.errandhub.model.BookingStatus;
import com.campus.errandhub.model.Review;
import com.campus.errandhub.storage.FileManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Stores reviews in a plain Review[] array plus a counter.
 *
 * <p>addReview receives the Booking itself, so the "only a COMPLETED booking
 * can be reviewed" rule is enforced inside the manager without needing a
 * reference to BookingManager.</p>
 */
@Service
public class ReviewManager {

    public static final int MAX_REVIEWS = 500;

    private final Review[] reviews = new Review[MAX_REVIEWS];
    private int reviewCount = 0;
    private int nextReviewId = 1;
    private final FileManager fileManager;

    /** Used by unit tests that do not need persistence. */
    public ReviewManager() {
        this.fileManager = null;
    }

    @Autowired
    public ReviewManager(FileManager fileManager) {
        this.fileManager = fileManager;
    }

    public Review addReview(Booking booking, int rating, String comment) {
        if (booking == null) {
            throw new InvalidDataException("booking is required.");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new InvalidDataException("Only COMPLETED bookings can be reviewed. Booking "
                    + booking.getId() + " is " + booking.getStatus() + ".");
        }
        if (hasReviewForBooking(booking.getId())) {
            throw new InvalidDataException("Booking " + booking.getId() + " already has a review.");
        }
        ensureCapacity();
        int id = nextReviewId;
        Review review = new Review(id, booking.getId(), booking.getStudentId(),
                booking.getVendorId(), booking.getServiceId(), rating, comment);
        reviews[reviewCount] = review;
        reviewCount++;
        nextReviewId++;
        saveReviews();
        return review;
    }

    public Review findByBooking(int bookingId) {
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getBookingId() == bookingId) {
                return reviews[i];
            }
        }
        throw new ReviewNotFoundException("No review found for booking " + bookingId + ".");
    }

    public boolean hasReviewForBooking(int bookingId) {
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getBookingId() == bookingId) {
                return true;
            }
        }
        return false;
    }

    public Review[] findByVendor(int vendorId) {
        int matches = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getVendorId() == vendorId) {
                matches++;
            }
        }
        Review[] result = new Review[matches];
        int index = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getVendorId() == vendorId) {
                result[index] = reviews[i];
                index++;
            }
        }
        return result;
    }

    public Review[] findByService(int serviceId) {
        int matches = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getServiceId() == serviceId) {
                matches++;
            }
        }
        Review[] result = new Review[matches];
        int index = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getServiceId() == serviceId) {
                result[index] = reviews[i];
                index++;
            }
        }
        return result;
    }

    /** Returns 0.0 when the vendor has no reviews yet. */
    public double getAverageRatingForVendor(int vendorId) {
        int total = 0;
        int count = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getVendorId() == vendorId) {
                total += reviews[i].getRating();
                count++;
            }
        }
        if (count == 0) {
            return 0.0;
        }
        return (double) total / count;
    }

    public double getAverageRatingForService(int serviceId) {
        int total = 0;
        int count = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getServiceId() == serviceId) {
                total += reviews[i].getRating();
                count++;
            }
        }
        if (count == 0) {
            return 0.0;
        }
        return (double) total / count;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    /** Persists direct edits made to a Review object. */
    public void saveAll() {
        saveReviews();
    }

    public int getNextReviewId() {
        return nextReviewId;
    }

    /** Used by FileManager in Phase 4. */
    public void addLoadedReview(Review review) {
        if (review == null) {
            throw new InvalidDataException("review must not be null.");
        }
        ensureCapacity();
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getId() == review.getId()) {
                throw new InvalidDataException("Duplicate review id " + review.getId() + ".");
            }
            if (reviews[i].getBookingId() == review.getBookingId()) {
                throw new InvalidDataException("Duplicate review for booking " + review.getBookingId() + ".");
            }
        }
        reviews[reviewCount] = review;
        reviewCount++;
        if (review.getId() >= nextReviewId) {
            nextReviewId = review.getId() + 1;
        }
    }

    private void ensureCapacity() {
        if (reviewCount >= reviews.length) {
            throw new InvalidDataException("Review storage is full (maximum " + MAX_REVIEWS + " reviews).");
        }
    }

    private void saveReviews() {
        if (fileManager != null) {
            fileManager.saveReviews(reviews, reviewCount);
        }
    }
}
