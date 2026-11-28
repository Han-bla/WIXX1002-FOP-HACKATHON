package com.campus.errandhub.exception;

/**
 * Thrown when the Smart Errand Assistant cannot build a plan, for example
 * because the deadline is in the past or the plan has no room left.
 */
public class ErrandPlanningException extends CampusHubException {

    public ErrandPlanningException(String message) {
        super(message);
    }
}
