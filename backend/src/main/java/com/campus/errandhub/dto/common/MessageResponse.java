package com.campus.errandhub.dto.common;

/** Small JSON body for operations that only need to confirm what happened. */
public class MessageResponse {

    private final String message;

    public MessageResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
