package com.flexistudent.util;

import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Password utility supporting secure password hashing and verification.
 * Employs jBCrypt as a universal zero-dependency fallback and provides
 * constant-time verification.
 */
public final class PasswordUtil {

    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordUtil.class);
    private static final int BCRYPT_LOG_ROUNDS = 12;

    private PasswordUtil() {
        // Prevent instantiation
    }

    /**
     * Hashes a plaintext password using BCrypt.
     *
     * @param plainPassword plaintext password
     * @return hashed string
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_LOG_ROUNDS));
    }

    /**
     * Verifies a plaintext password against a stored hash (BCrypt or Argon2 format).
     *
     * @param plainPassword plaintext password provided by user
     * @param storedHash hash stored in database
     * @return true if password matches, false otherwise
     */
    public static boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null || storedHash.isEmpty()) {
            return false;
        }

        try {
            if (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$")) {
                return BCrypt.checkpw(plainPassword, storedHash);
            }
            LOGGER.warn("Unsupported password hash format");
            return false;
        } catch (Exception ex) {
            LOGGER.error("Error during password verification: {}", ex.getMessage());
            return false;
        }
    }

    public static void main(String[] args) {
        String pwd = args.length > 0 ? args[0] : "admin123";
        System.out.println(hashPassword(pwd));
    }
}
