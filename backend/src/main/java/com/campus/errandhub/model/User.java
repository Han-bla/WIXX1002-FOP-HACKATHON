package com.campus.errandhub.model;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.util.Validation;

/**
 * Abstract parent of every account in Campus Errand Hub.
 *
 * <p>Abstract methods {@link #getRole()} and {@link #displayProfile()} force
 * each subclass to describe itself. A User[] array can then hold Students,
 * Vendors and Admins together, and Java calls the correct override at runtime
 * (dynamic dispatch / polymorphism).</p>
 *
 * <p>Passwords are NEVER stored in plain text: only a salted hash and its salt
 * are kept. Neither value is ever included in displayProfile().</p>
 */
public abstract class User {

    private final int id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String passwordHash;
    private String passwordSalt;
    private boolean active;

    protected User(int id, String username, String fullName, String email, String phone,
                   String passwordHash, String passwordSalt) {
        if (id <= 0) {
            throw new InvalidDataException("user id must be greater than zero.");
        }
        this.id = id;
        this.username = Validation.requireUsername(username);
        this.fullName = Validation.requireText(fullName, "fullName");
        this.email = Validation.requireEmail(email);
        this.phone = Validation.requirePhone(phone);
        this.passwordHash = Validation.requireText(passwordHash, "passwordHash");
        this.passwordSalt = Validation.requireText(passwordSalt, "passwordSalt");
        this.active = true;
    }

    /** STUDENT, VENDOR or ADMIN. Overridden by every subclass. */
    public abstract String getRole();

    /** Human-readable profile text. Overridden by every subclass. */
    public abstract String displayProfile();

    /**
     * Shared formatting used by subclass displayProfile() implementations.
     * Protected so subclasses can reuse it, but not callable from outside.
     */
    protected String commonProfileLines() {
        String nl = System.lineSeparator();
        StringBuilder text = new StringBuilder();
        text.append("ID       : ").append(id).append(nl);
        text.append("Username : ").append(username).append(nl);
        text.append("Full name: ").append(fullName).append(nl);
        text.append("Email    : ").append(email).append(nl);
        text.append("Phone    : ").append(phone).append(nl);
        text.append("Active   : ").append(active).append(nl);
        return text.toString();
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    /**
     * Uniqueness is checked by UserManager, not here: a single object cannot
     * see the other users.
     */
    public void setUsername(String username) {
        this.username = Validation.requireUsername(username);
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = Validation.requireText(fullName, "fullName");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = Validation.requireEmail(email);
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = Validation.requirePhone(phone);
    }

    /** Needed by AuthenticationService and FileManager. Never log this value. */
    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = Validation.requireText(passwordHash, "passwordHash");
    }

    /** Needed by AuthenticationService and FileManager. Never log this value. */
    public String getPasswordSalt() {
        return passwordSalt;
    }

    public void setPasswordSalt(String passwordSalt) {
        this.passwordSalt = Validation.requireText(passwordSalt, "passwordSalt");
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
