package com.campus.errandhub.exception;

/** Thrown when a booking cannot be found by id. */
public class BookingNotFoundException extends CampusHubException {

    public BookingNotFoundException(String message) {
        super(message);
    }
}
