package com.campus.errandhub.exception;

/** Thrown when a username/password combination is wrong or the account is inactive. */
public class InvalidLoginException extends CampusHubException {

    public InvalidLoginException(String message) {
        super(message);
    }
}
