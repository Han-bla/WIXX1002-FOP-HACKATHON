package com.campus.errandhub.dto.booking;

/** Wrapper so a list response can carry a count without a top-level JSON array. */
public class BookingListResponse {

    private final int count;
    private final BookingResponse[] bookings;

    public BookingListResponse(int count, BookingResponse[] bookings) {
        this.count = count;
        this.bookings = bookings;
    }

    public int getCount() {
        return count;
    }

    public BookingResponse[] getBookings() {
        return bookings;
    }
}
