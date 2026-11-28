package com.campus.errandhub.exception;

/**
 * Base class for every business exception in Campus Errand Hub.
 *
 * <p>It extends RuntimeException (unchecked) so managers can report a
 * meaningful error without forcing every caller to declare it. In Phase 5 a
 * single @RestControllerAdvice will catch CampusHubException and convert it
 * into a JSON error response.</p>
 */
public class CampusHubException extends RuntimeException {

    public CampusHubException(String message) {
        super(message);
    }

    public CampusHubException(String message, Throwable cause) {
        super(message, cause);
    }
}
