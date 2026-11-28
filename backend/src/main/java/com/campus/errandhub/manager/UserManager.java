package com.campus.errandhub.manager;

import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.UserAlreadyExistsException;
import com.campus.errandhub.exception.UserNotFoundException;
import com.campus.errandhub.model.Admin;
import com.campus.errandhub.model.Student;
import com.campus.errandhub.model.User;
import com.campus.errandhub.model.Vendor;
import com.campus.errandhub.storage.FileManager;
import com.campus.errandhub.util.Validation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Stores every user in ONE plain array of the abstract type User.
 *
 * <p>Because Student, Vendor and Admin all extend User, a single User[] can
 * hold all three roles. This is the clearest demonstration of polymorphism in
 * the project. No ArrayList, List, Map or Set is used.</p>
 *
 * <p>Registration methods receive an already-hashed password and its salt.
 * Phase 3's AuthenticationService will compute them; UserManager never sees a
 * plain-text password.</p>
 */
@Service
public class UserManager {

    public static final int MAX_USERS = 100;

    private final User[] users = new User[MAX_USERS];
    private int userCount = 0;
    private int nextUserId = 1;
    private final FileManager fileManager;

    /** Used by unit tests that do not need persistence. */
    public UserManager() {
        this.fileManager = null;
    }

    @Autowired
    public UserManager(FileManager fileManager) {
        this.fileManager = fileManager;
    }

    public Student registerStudent(String username, String fullName, String email, String phone,
                                   String passwordHash, String passwordSalt, String studentNumber) {
        ensureCapacity();
        ensureUnique(username, email);
        int id = nextUserId;
        Student student = new Student(id, username, fullName, email, phone,
                passwordHash, passwordSalt, studentNumber);
        users[userCount] = student;
        userCount++;
        nextUserId++;
        saveUsers();
        return student;
    }

    public Vendor registerVendor(String username, String fullName, String email, String phone,
                                 String passwordHash, String passwordSalt,
                                 String businessName, String businessLocation) {
        ensureCapacity();
        ensureUnique(username, email);
        int id = nextUserId;
        Vendor vendor = new Vendor(id, username, fullName, email, phone,
                passwordHash, passwordSalt, businessName, businessLocation, true);
        users[userCount] = vendor;
        userCount++;
        nextUserId++;
        saveUsers();
        return vendor;
    }

    public Admin registerAdmin(String username, String fullName, String email, String phone,
                               String passwordHash, String passwordSalt, String department) {
        ensureCapacity();
        ensureUnique(username, email);
        int id = nextUserId;
        Admin admin = new Admin(id, username, fullName, email, phone,
                passwordHash, passwordSalt, department);
        users[userCount] = admin;
        userCount++;
        nextUserId++;
        saveUsers();
        return admin;
    }

    public User findById(int id) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getId() == id) {
                return users[i];
            }
        }
        throw new UserNotFoundException("No user found with id " + id + ".");
    }

    public User findByUsername(String username) {
        String wanted = Validation.requireUsername(username);
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(wanted)) {
                return users[i];
            }
        }
        throw new UserNotFoundException("No user found with username " + wanted + ".");
    }

    /**
     * Login identifier: username OR email, case-insensitive. Using one method
     * for both lets the login form accept either one without extra branches.
     */
    public User findByIdentifier(String identifier) {
        String wanted = Validation.requireText(identifier, "identifier");
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(wanted)
                    || users[i].getEmail().equalsIgnoreCase(wanted)) {
                return users[i];
            }
        }
        throw new UserNotFoundException("No user found with username or email " + wanted + ".");
    }

    public User findByEmail(String email) {
        String wanted = Validation.requireEmail(email);
        for (int i = 0; i < userCount; i++) {
            if (users[i].getEmail().equalsIgnoreCase(wanted)) {
                return users[i];
            }
        }
        throw new UserNotFoundException("No user found with email " + wanted + ".");
    }

    /** Used by registration to give a precise duplicate-email error. */
    public boolean emailExists(String email) {
        String wanted = Validation.requireEmail(email);
        for (int i = 0; i < userCount; i++) {
            if (users[i].getEmail().equalsIgnoreCase(wanted)) {
                return true;
            }
        }
        return false;
    }

    /** Used by registration to give a precise duplicate-username error. */
    public boolean usernameExists(String username) {
        String wanted = Validation.requireUsername(username);
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(wanted)) {
                return true;
            }
        }
        return false;
    }

    /** Copy of the used slots, so callers cannot modify the internal array. */
    public User[] findAll() {
        User[] copy = new User[userCount];
        for (int i = 0; i < userCount; i++) {
            copy[i] = users[i];
        }
        return copy;
    }

    /**
     * Filters by role using two passes: count first, then fill.
     * The getRole() call is polymorphic - each subclass supplies its own value.
     */
    public User[] findByRole(String role) {
        String wanted = Validation.requireText(role, "role").toUpperCase(Locale.ROOT);
        int matches = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i].getRole().equals(wanted)) {
                matches++;
            }
        }
        User[] result = new User[matches];
        int index = 0;
        for (int i = 0; i < userCount; i++) {
            if (users[i].getRole().equals(wanted)) {
                result[index] = users[i];
                index++;
            }
        }
        return result;
    }

    /** Deactivates an account without deleting its booking history. */
    public void deactivateUser(int id) {
        findById(id).setActive(false);
        saveUsers();
    }

    public void activateUser(int id) {
        findById(id).setActive(true);
        saveUsers();
    }

    /** Persists direct edits made to a User object (profile changes). */
    public void saveAll() {
        saveUsers();
    }

    /**
     * Adds a user that was read from users.txt in Phase 4. The id comes from the
     * file, so nextUserId is moved forward to avoid future collisions.
     */
    public void addLoadedUser(User user) {
        if (user == null) {
            throw new InvalidDataException("user must not be null.");
        }
        ensureCapacity();
        for (int i = 0; i < userCount; i++) {
            if (users[i].getId() == user.getId()) {
                throw new UserAlreadyExistsException("Duplicate user id " + user.getId() + ".");
            }
            if (users[i].getUsername().equalsIgnoreCase(user.getUsername())) {
                throw new UserAlreadyExistsException("Duplicate username " + user.getUsername() + ".");
            }
            if (users[i].getEmail().equalsIgnoreCase(user.getEmail())) {
                throw new UserAlreadyExistsException("Duplicate email " + user.getEmail() + ".");
            }
        }
        users[userCount] = user;
        userCount++;
        if (user.getId() >= nextUserId) {
            nextUserId = user.getId() + 1;
        }
    }

    public int getUserCount() {
        return userCount;
    }

    public int getNextUserId() {
        return nextUserId;
    }

    private void ensureCapacity() {
        if (userCount >= users.length) {
            throw new InvalidDataException("User storage is full (maximum " + MAX_USERS + " users).");
        }
    }

    private void saveUsers() {
        if (fileManager != null) {
            fileManager.saveUsers(users, userCount);
        }
    }

    private void ensureUnique(String username, String email) {
        String cleanUsername = Validation.requireUsername(username);
        String cleanEmail = Validation.requireEmail(email);
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(cleanUsername)) {
                throw new UserAlreadyExistsException("Username is already taken: " + cleanUsername + ".");
            }
            if (users[i].getEmail().equalsIgnoreCase(cleanEmail)) {
                throw new UserAlreadyExistsException("Email is already registered: " + cleanEmail + ".");
            }
        }
    }
}
