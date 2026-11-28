package com.campus.errandhub.security;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.model.User;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * In-memory session store built from a plain Session[] array and a counter.
 *
 * <p>No Collections Framework type is used. Expired sessions are compacted out
 * with a manual shift, the same technique the managers use for deletes.</p>
 *
 * <p>A session is created on register/login and destroyed on logout or when it
 * expires. Tokens are 256 random bits encoded with Base64 URL-safe characters,
 * so guessing one is not practical.</p>
 */
@Service
public class SessionManager {

    public static final int MAX_SESSIONS = 500;
    public static final Duration SESSION_LIFETIME = Duration.ofHours(8);

    private final Session[] sessions = new Session[MAX_SESSIONS];
    private int sessionCount = 0;
    private final SecureRandom random = new SecureRandom();

    /** Creates a new session for the user and returns it. */
    public Session create(User user) {
        if (user == null) {
            throw new InvalidDataException("user is required.");
        }
        removeExpired();
        if (sessionCount >= sessions.length) {
            throw new InvalidDataException(
                    "Too many active sessions. Please try again later.");
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now();
        Session session = new Session(token, user.getId(), user.getRole(),
                now, now.plus(SESSION_LIFETIME));
        sessions[sessionCount] = session;
        sessionCount++;
        return session;
    }

    /**
     * Returns the session for this token, or null when it is unknown/expired.
     * Expired sessions are removed while searching.
     */
    public Session findByToken(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        Instant now = Instant.now();
        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i].getToken().equals(token)) {
                if (sessions[i].isExpired(now)) {
                    removeAt(i);
                    return null;
                }
                return sessions[i];
            }
        }
        return null;
    }

    /** Removes a token. Returns true when it existed. */
    public boolean invalidate(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i].getToken().equals(token)) {
                removeAt(i);
                return true;
            }
        }
        return false;
    }

    public int getSessionCount() {
        return sessionCount;
    }

    private void removeExpired() {
        Instant now = Instant.now();
        int write = 0;
        for (int read = 0; read < sessionCount; read++) {
            if (!sessions[read].isExpired(now)) {
                sessions[write] = sessions[read];
                write++;
            }
        }
        for (int i = write; i < sessionCount; i++) {
            sessions[i] = null;
        }
        sessionCount = write;
    }

    private void removeAt(int index) {
        for (int i = index; i < sessionCount - 1; i++) {
            sessions[i] = sessions[i + 1];
        }
        sessions[sessionCount - 1] = null;
        sessionCount--;
    }
}
