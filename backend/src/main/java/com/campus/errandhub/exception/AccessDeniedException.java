package com.campus.errandhub.exception;

/**
 * Thrown when a logged-in user has the wrong role, or tries to change another
 * user's data. Mapped to HTTP 403.
 *
 * <p>The name is intentionally our own class, not Spring Security's
 * AccessDeniedException: this project does not use Spring Security.</p>
 */
public class AccessDeniedException extends CampusHubException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
