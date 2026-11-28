package com.campus.errandhub.exception;

/** Thrown when a service listing cannot be found by id. */
public class ServiceNotFoundException extends CampusHubException {

    public ServiceNotFoundException(String message) {
        super(message);
    }
}
