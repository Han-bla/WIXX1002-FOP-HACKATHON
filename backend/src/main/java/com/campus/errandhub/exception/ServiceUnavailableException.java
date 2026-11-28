package com.campus.errandhub.exception;

/**
 * Thrown when a service cannot be booked: it is unavailable, the vendor is not
 * approved, or the requested slot is outside the opening hours.
 */
public class ServiceUnavailableException extends CampusHubException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
