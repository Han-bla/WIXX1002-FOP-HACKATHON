package com.campus.errandhub.exception;

/** Thrown when an errand cannot be found by id. */
public class ErrandNotFoundException extends CampusHubException {

    public ErrandNotFoundException(String message) {
        super(message);
    }
}
