package com.campus.errandhub.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void samePasswordAndSaltProduceSameHash() {
        String salt = PasswordHasher.newSalt();
        String first = PasswordHasher.hash("Student@123", salt);
        String second = PasswordHasher.hash("Student@123", salt);
        assertTrue(first.equals(second));
    }

    @Test
    void differentSaltsProduceDifferentHashes() {
        String saltA = PasswordHasher.newSalt();
        String saltB = PasswordHasher.newSalt();
        assertNotEquals(PasswordHasher.hash("Student@123", saltA),
                PasswordHasher.hash("Student@123", saltB));
    }

    @Test
    void matchesAcceptsCorrectPassword() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("Student@123", salt);
        assertTrue(PasswordHasher.matches("Student@123", salt, hash));
    }

    @Test
    void matchesRejectsWrongPassword() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("Student@123", salt);
        assertFalse(PasswordHasher.matches("student@123", salt, hash));
        assertFalse(PasswordHasher.matches("", salt, hash));
    }

    @Test
    void saltIsRandomAndNonEmpty() {
        String first = PasswordHasher.newSalt();
        String second = PasswordHasher.newSalt();
        assertFalse(first.isEmpty());
        assertNotEquals(first, second);
    }
}
