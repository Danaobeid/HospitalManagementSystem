package org.example.hospitalmanagementsystem.security;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthService {

    private static final String FIND_USER =
            "SELECT UserID, Username, PasswordHash, FullName, Role, IsActive, DoctorID "
                    + "FROM Users WHERE Username = ?";

    private final PasswordVerifier verifier;

    public AuthService(PasswordVerifier verifier) {
        this.verifier = verifier;
    }

    /**
     * Returns the user if the login is valid. Does not touch the Session.
     * Throws SecurityException with a message that is safe to show.
     */
    public User authenticate(String username, String password) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_USER)) {

            statement.setString(1, username);

            try (ResultSet row = statement.executeQuery()) {
                // Same message for both cases, so nobody can discover which usernames exist.
                if (!row.next() || !verifier.matches(password, row.getString("PasswordHash"))) {
                    throw new SecurityException("Incorrect username or password.");
                }
                if (!row.getBoolean("IsActive")) {
                    throw new SecurityException("This account is inactive. Contact the administrator.");
                }

                int id = row.getInt("DoctorID");
                Integer doctorId = row.wasNull() ? null : id;
                Role role = Role.valueOf(row.getString("Role"));

                if (role == Role.Doctor && doctorId == null) {
                    throw new SecurityException(
                            "This account is not linked to a doctor record. Contact the administrator.");
                }

                return new User(row.getInt("UserID"), row.getString("Username"),
                        row.getString("FullName"), role, doctorId);
            }
        }
    }
}