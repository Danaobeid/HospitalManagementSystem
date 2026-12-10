package org.example.hospitalmanagementsystem.model;

import java.time.LocalDateTime;

/** A login account as shown to the administrator. It never carries the password hash. */
public record UserAccount(int id, String username, String fullName, Role role, boolean active,
                          LocalDateTime createdAt, Integer doctorId, String doctorName) {
}
