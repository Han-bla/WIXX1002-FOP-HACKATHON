package com.campus.errandhub.exception;

/** Thrown when a username or email is already registered. */
public class UserAlreadyExistsException extends CampusHubException {

    public UserAlreadyExistsException(String message) {
        super(message);
    }
}
