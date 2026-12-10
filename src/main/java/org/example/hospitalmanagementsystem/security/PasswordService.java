package org.example.hospitalmanagementsystem.security;

import org.mindrot.jbcrypt.BCrypt;

import java.security.SecureRandom;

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

    /** A random password that satisfies RULES, without look-alike characters such as 0/O or 1/l. */
    public static String generateTemporary() {
        String alphabet = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        while (true) {
            StringBuilder password = new StringBuilder();
            for (int i = 0; i < 12; i++) {
                password.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }
            if (validate(password.toString()) == null) {
                return password.toString();
            }
        }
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