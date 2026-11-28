package com.campus.errandhub.dto.error;

/**
 * Every failed request returns this shape. "fieldErrors" is an array (possibly
 * empty), never a Map, so the frontend can loop over it simply.
 */
public class ApiErrorResponse {

    private final String timestamp;
    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final FieldErrorResponse[] fieldErrors;

    public ApiErrorResponse(String timestamp, int status, String error,
                            String message, String path,
                            FieldErrorResponse[] fieldErrors) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.fieldErrors = fieldErrors;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public FieldErrorResponse[] getFieldErrors() {
        return fieldErrors;
    }
}
