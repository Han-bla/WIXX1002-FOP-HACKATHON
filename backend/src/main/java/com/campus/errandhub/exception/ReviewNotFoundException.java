package com.campus.errandhub.exception;

/** Thrown when a review cannot be found for a booking. */
public class ReviewNotFoundException extends CampusHubException {

    public ReviewNotFoundException(String message) {
        super(message);
    }
}
