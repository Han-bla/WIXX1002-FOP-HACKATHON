package com.campus.errandhub.exception;

/**
 * Thrown when an endpoint needs a logged-in user but the Authorization header
 * is missing, malformed, expired or no longer valid. Mapped to HTTP 401.
 */
public class AuthenticationRequiredException extends CampusHubException {

    public AuthenticationRequiredException(String message) {
        super(message);
    }
}
