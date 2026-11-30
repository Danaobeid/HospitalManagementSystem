package org.example.hospitalmanagementsystem.security;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordService {

    public static final String RULES =
            "Password must be 8-72 characters and contain at least one letter and one digit.";

    private PasswordService() {}

    /** Returns null if valid, otherwise a message that is safe to show. */
    public static String validate(String plain) {
        if (plain == null || plain.length() < 8 || plain.length() > 72
                || plain.chars().noneMatch(Character::isLetter)
                || plain.chars().noneMatch(Character::isDigit)) {
            return RULES;
        }
        return null;
    }

    public static String hash(String plain) {
        String error = validate(plain);
        if (error != null) throw new IllegalArgumentException(error);
        return BCrypt.hashpw(plain, BCrypt.gensalt(10));
    }

    public static boolean matches(String plain, String storedHash) {
        if (plain == null || storedHash == null) return false;
        try {
            return BCrypt.checkpw(plain, storedHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}