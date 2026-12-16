package com.irctc.utility;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Secure salted password hashing using Java's built-in PBKDF2WithHmacSHA256.
 *
 * Stored format (single string, safe to keep in a VARCHAR column):
 *   PBKDF2WithHmacSHA256$iterations$Base64salt$Base64hash
 *
 * Every password gets its own random 16-byte salt, so two users with the same
 * password get different stored values. The iteration count is stored with the hash,
 * so it can be raised later without breaking existing accounts.
 * Plain-text passwords are never stored, returned or printed by this class.
 */
public final class PasswordHasher {

    public static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    public static final int DEFAULT_ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /** Hashes a plain-text password with a fresh random salt. */
    public static String hash(String plainPassword) {
        return hash(plainPassword, DEFAULT_ITERATIONS);
    }

    static String hash(String plainPassword, int iterations) {
        if (plainPassword == null) {
            throw new IllegalArgumentException("Password must not be null");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] derived = derive(plainPassword, salt, iterations, KEY_BITS);
        return ALGORITHM + "$" + iterations + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(derived);
    }

    /** Returns true only if the plain password matches the stored hash (constant-time compare). */
    public static boolean verify(String plainPassword, String storedHash) {
        if (plainPassword == null || !isHashed(storedHash)) {
            return false;
        }
        try {
            String[] parts = storedHash.split("\\$");
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = derive(plainPassword, salt, iterations, expected.length * 8);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false; // malformed hash (bad number / Base64)
        }
    }

    /** True if the value looks like a hash produced by this class (not a plain-text password). */
    public static boolean isHashed(String value) {
        if (value == null) {
            return false;
        }
        String[] parts = value.split("\\$");
        return parts.length == 4 && ALGORITHM.equals(parts[0]);
    }

    private static byte[] derive(String password, byte[] salt, int iterations, int keyBits) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyBits);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 not available: " + e.getMessage(), e);
        } finally {
            spec.clearPassword();
        }
    }
}
