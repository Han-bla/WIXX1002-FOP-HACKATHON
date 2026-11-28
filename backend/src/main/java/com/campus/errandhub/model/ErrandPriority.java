package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;

import java.util.Locale;

/**
 * Student-chosen priority for an errand. The weight is used by the Smart
 * Errand Assistant later: URGENT (4) is planned before LOW (1).
 */
public enum ErrandPriority {
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    URGENT(4);

    private final int weight;

    ErrandPriority(int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public static ErrandPriority fromText(String text) {
        if (text == null) {
            throw new InvalidDataException("priority is required.");
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        ErrandPriority[] all = values();
        for (int i = 0; i < all.length; i++) {
            if (all[i].name().equals(normalized)) {
                return all[i];
            }
        }
        throw new InvalidDataException("Unknown errand priority: " + text);
    }
}
