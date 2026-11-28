package com.campus.errandhub.dto.auth;

import jakarta.validation.constraints.NotBlank;

/** Body for POST /api/auth/login. "identifier" may be a username or an email. */
public class LoginRequest {

    @NotBlank(message = "identifier is required.")
    private String identifier;

    @NotBlank(message = "password is required.")
    private String password;

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
