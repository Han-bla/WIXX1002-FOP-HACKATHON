package com.campus.errandhub.exception;

/** Thrown when a user cannot be found by id or username. */
public class UserNotFoundException extends CampusHubException {

    public UserNotFoundException(String message) {
        super(message);
    }
}
