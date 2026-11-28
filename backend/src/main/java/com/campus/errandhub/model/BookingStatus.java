package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;

import java.util.Locale;

/**
 * Booking lifecycle. The allowed moves are defined here so the rule lives in
 * Java and is reused by Booking, BookingManager and BookingService.
 *
 * PENDING              -> ACCEPTED | REJECTED | CANCELLED
 * ACCEPTED             -> IN_PROGRESS | CANCELLED
 * IN_PROGRESS          -> READY_FOR_COLLECTION
 * READY_FOR_COLLECTION -> COMPLETED
 *
 * COMPLETED, REJECTED and CANCELLED are final: no move leaves them.
 */
public enum BookingStatus {
    PENDING,
    ACCEPTED,
    IN_PROGRESS,
    READY_FOR_COLLECTION,
    COMPLETED,
    REJECTED,
    CANCELLED;

    public boolean canTransitionTo(BookingStatus next) {
        if (next == null) {
            return false;
        }
        switch (this) {
            case PENDING:
                return next == ACCEPTED || next == REJECTED || next == CANCELLED;
            case ACCEPTED:
                return next == IN_PROGRESS || next == CANCELLED;
            case IN_PROGRESS:
                return next == READY_FOR_COLLECTION;
            case READY_FOR_COLLECTION:
                return next == COMPLETED;
            default:
                return false;
        }
    }

    public boolean isFinal() {
        return this == COMPLETED || this == REJECTED || this == CANCELLED;
    }

    public static BookingStatus fromText(String text) {
        if (text == null) {
            throw new InvalidDataException("status is required.");
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        BookingStatus[] all = values();
        for (int i = 0; i < all.length; i++) {
            if (all[i].name().equals(normalized)) {
                return all[i];
            }
        }
        throw new InvalidDataException("Unknown booking status: " + text);
    }
}
