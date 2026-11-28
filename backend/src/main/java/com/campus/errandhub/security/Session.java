package com.campus.errandhub.security;

import java.time.Instant;

/**
 * One logged-in session. The token is a random value that the client sends in
 * the Authorization header. Sessions live in memory only and are never written
 * to the text files: a server restart simply asks everyone to log in again.
 */
public class Session {

    private final String token;
    private final int userId;
    private final String role;
    private final Instant createdAt;
    private final Instant expiresAt;

    public Session(String token, int userId, String role, Instant createdAt, Instant expiresAt) {
        if (token == null || token.isEmpty()) {
            throw new IllegalArgumentException("token must not be empty.");
        }
        if (userId <= 0) {
            throw new IllegalArgumentException("userId must be greater than zero.");
        }
        if (role == null || role.isEmpty()) {
            throw new IllegalArgumentException("role must not be empty.");
        }
        if (createdAt == null || expiresAt == null) {
            throw new IllegalArgumentException("createdAt and expiresAt are required.");
        }
        this.token = token;
        this.userId = userId;
        this.role = role;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public String getToken() {
        return token;
    }

    public int getUserId() {
        return userId;
    }

    public String getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
