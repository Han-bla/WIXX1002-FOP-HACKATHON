package com.campus.errandhub.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * PBKDF2 password hashing with a random salt per user.
 *
 * <p>Plain-text passwords are never stored or logged. users.txt contains only
 * the Base64 salt and the Base64 hash. PBKDF2 is part of the JDK, so no extra
 * dependency is required.</p>
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_LENGTH_BYTES = 16;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
        // utility class
    }

    /** Creates a new random salt, Base64 encoded for text storage. */
    public static String newSalt() {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /** Hashes a password with the supplied Base64 salt. */
    public static String hash(String password, String base64Salt) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("password must not be empty.");
        }
        if (base64Salt == null || base64Salt.isEmpty()) {
            throw new IllegalArgumentException("salt must not be empty.");
        }
        byte[] salt = Base64.getDecoder().decode(base64Salt);
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Password hashing is not available in this JVM.", ex);
        } finally {
            spec.clearPassword();
        }
    }

    /** Constant-time comparison; returns true only for the matching password. */
    public static boolean matches(String password, String base64Salt, String expectedHash) {
        if (password == null || password.isEmpty()
                || base64Salt == null || expectedHash == null) {
            return false;
        }
        String actualHash = hash(password, base64Salt);
        return MessageDigest.isEqual(
                actualHash.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                expectedHash.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
