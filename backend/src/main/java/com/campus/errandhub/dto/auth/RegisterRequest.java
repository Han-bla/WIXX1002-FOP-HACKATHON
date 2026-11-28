package com.campus.errandhub.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body for POST /api/auth/register.
 *
 * <p>The role decides which extra fields are required:
 * STUDENT needs studentNumber; VENDOR needs businessName and businessLocation.
 * Those conditional rules are checked in AuthenticationService, because Jakarta
 * bean validation cannot easily express "required only for one role".</p>
 */
public class RegisterRequest {

    @NotBlank(message = "role is required.")
    private String role;

    @NotBlank(message = "username is required.")
    @Size(min = 3, max = 20, message = "username must be 3 to 20 characters.")
    private String username;

    @NotBlank(message = "password is required.")
    @Size(min = 8, max = 64, message = "password must be 8 to 64 characters.")
    private String password;

    @NotBlank(message = "fullName is required.")
    private String fullName;

    @NotBlank(message = "email is required.")
    @Email(message = "email must be a valid address.")
    private String email;

    @NotBlank(message = "phone is required.")
    private String phone;

    private String studentNumber;
    private String businessName;
    private String businessLocation;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public void setStudentNumber(String studentNumber) {
        this.studentNumber = studentNumber;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getBusinessLocation() {
        return businessLocation;
    }

    public void setBusinessLocation(String businessLocation) {
        this.businessLocation = businessLocation;
    }
}
