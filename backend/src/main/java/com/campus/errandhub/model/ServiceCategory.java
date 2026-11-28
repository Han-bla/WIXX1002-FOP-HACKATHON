package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;

import java.util.Locale;

/** The categories a student can browse in the marketplace. */
public enum ServiceCategory {
    PRINTING,
    LAUNDRY,
    PARCEL,
    ESSENTIALS,
    DELIVERY,
    OTHER;

    /**
     * Converts text from a file or an API request into a category.
     * We loop over values() with a normal for loop - values() returns a plain array.
     */
    public static ServiceCategory fromText(String text) {
        if (text == null) {
            throw new InvalidDataException("category is required.");
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        ServiceCategory[] all = values();
        for (int i = 0; i < all.length; i++) {
            if (all[i].name().equals(normalized)) {
                return all[i];
            }
        }
        throw new InvalidDataException("Unknown category: " + text);
    }
}
