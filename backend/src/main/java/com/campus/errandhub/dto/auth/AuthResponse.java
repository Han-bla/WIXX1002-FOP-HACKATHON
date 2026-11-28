package com.campus.errandhub.dto.auth;

import com.campus.errandhub.dto.user.UserResponse;

/**
 * Returned by register and login. The client sends the token back as
 * "Authorization: Bearer <token>" on every protected request.
 */
public class AuthResponse {

    private final String token;
    private final String tokenType;
    private final String expiresAt;
    private final UserResponse user;

    public AuthResponse(String token, String tokenType, String expiresAt, UserResponse user) {
        this.token = token;
        this.tokenType = tokenType;
        this.expiresAt = expiresAt;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public String getExpiresAt() {
        return expiresAt;
    }

    public UserResponse getUser() {
        return user;
    }
}
