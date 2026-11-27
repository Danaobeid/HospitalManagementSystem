package org.example.hospitalmanagementsystem.security;

/** The connection point for the password-hashing code written by your partner. */
@FunctionalInterface
public interface PasswordVerifier {
    boolean matches(String plainPassword, String storedHash);
}