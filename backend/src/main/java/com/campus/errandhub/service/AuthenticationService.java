package com.campus.errandhub.service;

import com.campus.errandhub.dto.auth.AuthResponse;
import com.campus.errandhub.dto.auth.LoginRequest;
import com.campus.errandhub.dto.auth.RegisterRequest;
import com.campus.errandhub.dto.user.UserResponse;
import com.campus.errandhub.exception.AccessDeniedException;
import com.campus.errandhub.exception.AuthenticationRequiredException;
import com.campus.errandhub.exception.InvalidDataException;
import com.campus.errandhub.exception.InvalidLoginException;
import com.campus.errandhub.exception.UserAlreadyExistsException;
import com.campus.errandhub.exception.UserNotFoundException;
import com.campus.errandhub.manager.UserManager;
import com.campus.errandhub.model.User;
import com.campus.errandhub.security.Session;
import com.campus.errandhub.security.SessionManager;
import com.campus.errandhub.util.PasswordHasher;
import com.campus.errandhub.util.Validation;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Registration, login, token authentication and role checks.
 *
 * <p>Every protected endpoint calls {@link #authenticate(String)} with the raw
 * Authorization header. The resulting User is loaded from the Java array, so a
 * client can never choose its own id or role by editing JSON.</p>
 */
@Service
public class AuthenticationService {

    private final UserManager userManager;
    private final SessionManager sessionManager;

    public AuthenticationService(UserManager userManager, SessionManager sessionManager) {
        this.userManager = userManager;
        this.sessionManager = sessionManager;
    }

    /**
     * Registers a STUDENT or VENDOR, hashes the password and logs the new user
     * in immediately. ADMIN accounts are not created through the public API.
     */
    public AuthResponse register(RegisterRequest request) {
        if (request == null) {
            throw new InvalidDataException("registration body is required.");
        }
        String role = normalizeRole(request.getRole());

        // Validate everything BEFORE the expensive PBKDF2 hashing step.
        String username = Validation.requireUsername(request.getUsername());
        String email = Validation.requireEmail(request.getEmail());
        String fullName = Validation.requireText(request.getFullName(), "fullName");
        String phone = Validation.requirePhone(request.getPhone());
        String password = Validation.requirePassword(request.getPassword());

        if (userManager.usernameExists(username)) {
            throw new UserAlreadyExistsException("Username is already taken: " + username + ".");
        }
        if (userManager.emailExists(email)) {
            throw new UserAlreadyExistsException("Email is already registered: " + email + ".");
        }

        User user;
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash(password, salt);

        if ("STUDENT".equals(role)) {
            String studentNumber = Validation.requireText(
                    request.getStudentNumber(), "studentNumber");
            user = userManager.registerStudent(username, fullName, email, phone,
                    hash, salt, studentNumber);
        } else {
            String businessName = Validation.requireText(
                    request.getBusinessName(), "businessName");
            String businessLocation = Validation.requireText(
                    request.getBusinessLocation(), "businessLocation");
            user = userManager.registerVendor(username, fullName, email, phone,
                    hash, salt, businessName, businessLocation);
        }
        return createAuthResponse(user);
    }

    /**
     * Accepts a username or an email as the identifier. Every failure returns
     * the same generic message so an attacker cannot discover which accounts
     * exist.
     */
    public AuthResponse login(LoginRequest request) {
        if (request == null) {
            throw new InvalidLoginException("Invalid username/email or password.");
        }
        String identifier = Validation.requireText(request.getIdentifier(), "identifier");
        String password = request.getPassword();
        if (password == null || password.isEmpty()) {
            throw new InvalidLoginException("Invalid username/email or password.");
        }

        User user;
        try {
            user = userManager.findByIdentifier(identifier);
        } catch (UserNotFoundException ex) {
            throw new InvalidLoginException("Invalid username/email or password.");
        }

        if (!user.isActive()) {
            throw new InvalidLoginException("This account is inactive. Please contact an administrator.");
        }
        if (!PasswordHasher.matches(password, user.getPasswordSalt(), user.getPasswordHash())) {
            throw new InvalidLoginException("Invalid username/email or password.");
        }
        return createAuthResponse(user);
    }

    /**
     * Reads "Authorization: Bearer <token>", finds the session, then loads the
     * current user. Throws 401 when anything is missing, expired or inactive.
     */
    public User authenticate(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        Session session = sessionManager.findByToken(token);
        if (session == null) {
            throw new AuthenticationRequiredException(
                    "Your session is invalid or has expired. Please log in again.");
        }

        User user;
        try {
            user = userManager.findById(session.getUserId());
        } catch (UserNotFoundException ex) {
            sessionManager.invalidate(token);
            throw new AuthenticationRequiredException("Your account no longer exists.");
        }
        if (!user.isActive()) {
            sessionManager.invalidate(token);
            throw new AuthenticationRequiredException("This account is inactive.");
        }
        return user;
    }

    /** Throws 403 unless the authenticated user has one of the given roles. */
    public User requireRole(User user, String... roles) {
        if (user == null) {
            throw new AuthenticationRequiredException("Authentication is required.");
        }
        for (int i = 0; i < roles.length; i++) {
            if (user.getRole().equals(roles[i])) {
                return user;
            }
        }
        throw new AccessDeniedException(
                "This action requires role " + joinRoles(roles) + ".");
    }

    public void logout(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        sessionManager.invalidate(token);
    }

    private AuthResponse createAuthResponse(User user) {
        Session session = sessionManager.create(user);
        return new AuthResponse(
                session.getToken(),
                "Bearer",
                session.getExpiresAt().toString(),
                UserResponse.from(user));
    }

    private String normalizeRole(String roleText) {
        String role = Validation.requireText(roleText, "role").toUpperCase(Locale.ROOT);
        if (!"STUDENT".equals(role) && !"VENDOR".equals(role)) {
            throw new InvalidDataException(
                    "Public registration is only available for STUDENT and VENDOR.");
        }
        return role;
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            throw new AuthenticationRequiredException(
                    "Authorization header with a Bearer token is required.");
        }
        String trimmed = authorizationHeader.trim();
        if (!trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new AuthenticationRequiredException(
                    "Authorization header must use the Bearer scheme.");
        }
        String token = trimmed.substring(7).trim();
        if (token.isEmpty()) {
            throw new AuthenticationRequiredException("Bearer token is missing.");
        }
        return token;
    }

    private String joinRoles(String[] roles) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < roles.length; i++) {
            if (i > 0) {
                text.append(" or ");
            }
            text.append(roles[i]);
        }
        return text.toString();
    }
}
