package com.campus.errandhub.dto.error;

/** One failed bean-validation field. Kept as a plain object, not a Map. */
public class FieldErrorResponse {

    private final String field;
    private final String message;

    public FieldErrorResponse(String field, String message) {
        this.field = field;
        this.message = message;
    }

    public String getField() {
        return field;
    }

    public String getMessage() {
        return message;
    }
}
