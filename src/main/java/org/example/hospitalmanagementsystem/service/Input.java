package org.example.hospitalmanagementsystem.service;

/** Input checks shared by the DAOs. Failures throw IllegalArgumentException with a readable message. */
public final class Input {

    private Input() {
    }

    public static String required(String value, String label, int max) {
        String clean = optional(value, label, max);
        if (clean == null) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return clean;
    }

    /** Trims the value. Empty text becomes null. */
    public static String optional(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String clean = value.trim();
        if (clean.length() > max) {
            throw new IllegalArgumentException(label + " can be at most " + max + " characters.");
        }
        return clean;
    }

    public static String email(String value) {
        String clean = optional(value, "Email", 120);
        if (clean != null && !clean.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email format is not valid (example: name@example.com).");
        }
        return clean;
    }

    public static String phone(String value) {
        String clean = optional(value, "Phone", 25);
        if (clean != null && !clean.matches("[0-9+\\- ]{6,25}")) {
            throw new IllegalArgumentException("Phone must be 6-25 characters: digits, spaces, + or -.");
        }
        return clean;
    }

    /** True when search text should be treated as a record ID. */
    public static boolean isId(String text) {
        return text != null && text.trim().matches("\\d{1,9}");
    }
}
