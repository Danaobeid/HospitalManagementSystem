package org.example.hospitalmanagementsystem.dao;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.model.UserAccount;
import org.example.hospitalmanagementsystem.security.Authorization;
import org.example.hospitalmanagementsystem.security.PasswordService;
import org.example.hospitalmanagementsystem.security.Session;
import org.example.hospitalmanagementsystem.service.Input;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Rules:
 * - Only the administrator manages accounts. Every user may change their own password.
 * - The password hash is never sent to the screens.
 * - A Doctor account must be linked to a doctor, and each doctor has at most one account.
 * - Administrators cannot deactivate themselves or change their own role, so one always remains.
 */
public class UserDao {

    private static final int DUPLICATE_KEY = 1062;

    /** Empty text returns every account. Searches username and full name. */
    public List<UserAccount> search(String text) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        String sql = "SELECT u.UserID, u.Username, u.FullName, u.Role, u.IsActive, u.CreatedAt, u.DoctorID, "
                + "CONCAT(d.FirstName, ' ', d.LastName) FROM Users u "
                + "LEFT JOIN Doctor d ON d.DoctorID = u.DoctorID "
                + "WHERE u.Username LIKE ? OR u.FullName LIKE ? ORDER BY u.UserID";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            String like = "%" + (text == null ? "" : text.trim()) + "%";
            s.setString(1, like);
            s.setString(2, like);
            List<UserAccount> result = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    int doctor = r.getInt(7);
                    Integer doctorId = r.wasNull() ? null : doctor;
                    result.add(new UserAccount(r.getInt(1), r.getString(2), r.getString(3),
                            Role.valueOf(r.getString(4)), r.getBoolean(5),
                            r.getTimestamp(6).toLocalDateTime(), doctorId, r.getString(8)));
                }
            }
            return result;
        }
    }

    /** Doctors that can be linked to an account. */
    public List<Option> doctors() throws SQLException {
        Authorization.requireRole(Role.Administrator);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT DoctorID, CONCAT(FirstName, ' ', LastName) "
                     + "FROM Doctor ORDER BY FirstName, LastName");
             ResultSet r = s.executeQuery()) {
            List<Option> result = new ArrayList<>();
            while (r.next()) {
                result.add(new Option(r.getInt(1), r.getString(2)));
            }
            return result;
        }
    }

    public void create(String username, String fullName, Role role, Integer doctorId, String password)
            throws SQLException {
        Authorization.requireRole(Role.Administrator);
        String name = checkUsername(username);
        String full = Input.required(fullName, "Full name", 120);
        Integer doctor = checkRole(role, doctorId);
        String hash = PasswordService.hash(password);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("INSERT INTO Users (Username, FullName, Role, DoctorID, "
                     + "PasswordHash, IsActive) VALUES (?, ?, ?, ?, ?, 1)")) {
            bind(s, name, full, role, doctor);
            s.setString(5, hash);
            s.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw explain(e);
        }
    }

    public void update(int id, String username, String fullName, Role role, Integer doctorId) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        String name = checkUsername(username);
        String full = Input.required(fullName, "Full name", 120);
        Integer doctor = checkRole(role, doctorId);
        if (isSelf(id) && role != Role.Administrator) {
            throw new IllegalArgumentException("You cannot change the role of your own account.");
        }
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("UPDATE Users SET Username = ?, FullName = ?, Role = ?, "
                     + "DoctorID = ? WHERE UserID = ?")) {
            bind(s, name, full, role, doctor);
            s.setInt(5, id);
            requireUpdated(s);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw explain(e);
        }
    }

    public void setActive(int id, boolean active) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        if (isSelf(id) && !active) {
            throw new IllegalArgumentException("You cannot deactivate your own account.");
        }
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("UPDATE Users SET IsActive = ? WHERE UserID = ?")) {
            s.setBoolean(1, active);
            s.setInt(2, id);
            requireUpdated(s);
        }
    }

    /** Replaces a forgotten password with a temporary one. */
    public void resetPassword(int id, String newPassword) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        storePassword(id, newPassword);
    }

    /** Lets the signed-in user replace their own password. */
    public void changeOwnPassword(String current, String newPassword, String repeated) throws SQLException {
        User user = Session.getCurrentUser();
        if (newPassword == null || !newPassword.equals(repeated)) {
            throw new IllegalArgumentException("The two new passwords do not match.");
        }
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT PasswordHash FROM Users WHERE UserID = ?")) {
            s.setInt(1, user.getUserId());
            try (ResultSet r = s.executeQuery()) {
                if (!r.next() || !PasswordService.matches(current, r.getString(1))) {
                    throw new SecurityException("Your current password is not correct.");
                }
            }
        }
        storePassword(user.getUserId(), newPassword);
    }

    private void storePassword(int id, String password) throws SQLException {
        String hash = PasswordService.hash(password);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("UPDATE Users SET PasswordHash = ? WHERE UserID = ?")) {
            s.setString(1, hash);
            s.setInt(2, id);
            requireUpdated(s);
        }
    }

    private static boolean isSelf(int id) {
        return Session.getCurrentUser().getUserId() == id;
    }

    private static String checkUsername(String username) {
        String clean = Input.required(username, "Username", 50);
        if (!clean.matches("[A-Za-z0-9._-]{3,50}")) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters: letters, digits, dot, underscore or hyphen.");
        }
        return clean;
    }

    /** Returns the doctor link to store: required for the Doctor role, empty for the others. */
    private static Integer checkRole(Role role, Integer doctorId) {
        if (role == null) {
            throw new IllegalArgumentException("Choose a role.");
        }
        if (role != Role.Doctor) {
            return null;
        }
        if (doctorId == null) {
            throw new IllegalArgumentException("Choose the doctor this account belongs to.");
        }
        return doctorId;
    }

    private static void bind(PreparedStatement s, String username, String fullName, Role role, Integer doctorId)
            throws SQLException {
        s.setString(1, username);
        s.setString(2, fullName);
        s.setString(3, role.name());
        if (doctorId == null) {
            s.setNull(4, Types.INTEGER);
        } else {
            s.setInt(4, doctorId);
        }
    }

    private static void requireUpdated(PreparedStatement s) throws SQLException {
        if (s.executeUpdate() == 0) {
            throw new IllegalArgumentException("This account no longer exists. Refresh the list.");
        }
    }

    private static IllegalArgumentException explain(SQLIntegrityConstraintViolationException e) {
        if (e.getErrorCode() != DUPLICATE_KEY) {
            return new IllegalArgumentException("The selected doctor no longer exists. Refresh and try again.", e);
        }
        // The server names the violated key: "... for key 'DoctorID'" (or 'Users.DoctorID').
        boolean doctorTaken = e.getMessage() != null && e.getMessage().endsWith("DoctorID'");
        return new IllegalArgumentException(doctorTaken
                ? "This doctor already has a user account." : "This username is already taken.", e);
    }
}
