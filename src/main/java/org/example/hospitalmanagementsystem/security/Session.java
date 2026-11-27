package org.example.hospitalmanagementsystem.security;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;

import java.util.Arrays;

public final class Session {

    private static User currentUser;

    private Session() {
    }

    public static void login(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User is required.");
        }

        currentUser = user;
    }

    public static User getCurrentUser() {
        if (currentUser == null) {
            throw new IllegalStateException("Please log in first.");
        }

        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void logout() {
        currentUser = null;
    }

    public static User requireRole(Role... allowed) {
        if (!Session.isLoggedIn()) {
            throw new SecurityException("Please log in first.");
        }
        User user = Session.getCurrentUser();
        if (!Arrays.asList(allowed).contains(user.getRole())) {
            throw new SecurityException("You do not have permission to do this.");
        }
        return user;
    }
}