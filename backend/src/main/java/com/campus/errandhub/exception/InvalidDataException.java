package com.campus.errandhub.exception;

/** Thrown when a field value or an object state fails validation. */
public class InvalidDataException extends CampusHubException {

    public InvalidDataException(String message) {
        super(message);
    }
}
