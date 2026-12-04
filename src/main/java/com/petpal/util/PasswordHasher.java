package com.petpal.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/** PBKDF2-HMAC-SHA256 password hashing compatible with the schema seed format. */
public final class PasswordHasher {
    private static final String ALGORITHM_NAME = "pbkdf2_sha256";
    private static final String JDK_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int MAX_ACCEPTED_ITERATIONS = 2_000_000;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /** Verifies a password against the schema's encoded PBKDF2 representation. */
    public static boolean verify(char[] password, String encodedHash) throws GeneralSecurityException {
        if (password == null || encodedHash == null) {
            return false;
        }
        String[] parts = encodedHash.split("\\$", -1);
        if (parts.length != 4 || !ALGORITHM_NAME.equals(parts[0])) {
            return false;
        }

        final int iterations;
        final byte[] salt;
        final byte[] expectedKey;
        try {
            iterations = Integer.parseInt(parts[1]);
            salt = Base64.getDecoder().decode(parts[2]);
            expectedKey = Base64.getDecoder().decode(parts[3]);
        } catch (IllegalArgumentException exception) {
            return false;
        }
        if (iterations < 1 || iterations > MAX_ACCEPTED_ITERATIONS
                || salt.length < SALT_LENGTH_BYTES || expectedKey.length != KEY_LENGTH_BITS / 8) {
            return false;
        }

        byte[] actualKey = derive(password, salt, iterations, expectedKey.length * 8);
        try {
            return MessageDigest.isEqual(expectedKey, actualKey);
        } finally {
            Arrays.fill(actualKey, (byte) 0);
            Arrays.fill(expectedKey, (byte) 0);
        }
    }

    /** Creates a salted PBKDF2-HMAC-SHA256 hash for future staff password updates. */
    public static String hash(char[] password) throws GeneralSecurityException {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password is required.");
        }
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        byte[] derivedKey = derive(password, salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            return ALGORITHM_NAME + "$" + ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(derivedKey);
        } finally {
            Arrays.fill(derivedKey, (byte) 0);
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations, int keyLengthBits)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLengthBits);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(JDK_ALGORITHM);
            return factory.generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
