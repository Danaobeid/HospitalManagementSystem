package org.example.hospitalmanagementsystem.security;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;

    public final class Authorization {

        private Authorization() {
        }

        public static void requireRole(Role... allowedRoles) {
            User user = Session.getCurrentUser();

            for (Role role : allowedRoles) {
                if (user.getRole() == role) {
                    return;
                }
            }

            throw new SecurityException(
                    "You do not have permission to perform this operation."
            );
        }
    }

