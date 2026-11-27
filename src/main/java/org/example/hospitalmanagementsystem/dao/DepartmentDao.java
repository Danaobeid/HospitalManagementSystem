package org.example.hospitalmanagementsystem.dao;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.model.Department;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Authorization;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

public class DepartmentDao {

    /** Empty text returns every department. Searches name and location. */
    public List<Department> search(String text) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist);
        String sql = "SELECT DepartmentID, DepartmentName, Location, Phone FROM Department "
                + "WHERE DepartmentName LIKE ? OR Location LIKE ? ORDER BY DepartmentName";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            String like = "%" + (text == null ? "" : text.trim()) + "%";
            s.setString(1, like);
            s.setString(2, like);
            List<Department> result = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    result.add(new Department(r.getInt(1), r.getString(2), r.getString(3), r.getString(4)));
                }
            }
            return result;
        }
    }

    public void add(String name, String location, String phone) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        save("INSERT INTO Department (DepartmentName, Location, Phone) VALUES (?, ?, ?)",
                null, name, location, phone);
    }

    public void update(int id, String name, String location, String phone) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        save("UPDATE Department SET DepartmentName = ?, Location = ?, Phone = ? WHERE DepartmentID = ?",
                id, name, location, phone);
    }

    public void delete(int id) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        String linked = "This department still has doctors. Move them to another department first.";
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement s = c.prepareStatement("SELECT COUNT(*) FROM Doctor WHERE DepartmentID = ?")) {
                s.setInt(1, id);
                try (ResultSet r = s.executeQuery()) {
                    r.next();
                    if (r.getInt(1) > 0) {
                        throw new IllegalArgumentException(linked);
                    }
                }
            }
            try (PreparedStatement s = c.prepareStatement("DELETE FROM Department WHERE DepartmentID = ?")) {
                s.setInt(1, id);
                if (s.executeUpdate() == 0) {
                    throw new IllegalArgumentException("This department no longer exists. Refresh the list.");
                }
            } catch (SQLIntegrityConstraintViolationException e) {
                // A doctor was added between the check and the delete.
                throw new IllegalArgumentException(linked);
            }
        }
    }

    private void save(String sql, Integer id, String name, String location, String phone) throws SQLException {
        String cleanName = clean(name);
        String cleanLocation = clean(location);
        String cleanPhone = clean(phone);
        if (cleanName == null) {
            throw new IllegalArgumentException("Department name is required.");
        }
        if (cleanName.length() > 100 || (cleanLocation != null && cleanLocation.length() > 100)) {
            throw new IllegalArgumentException("Name and location can be at most 100 characters.");
        }
        if (cleanPhone != null && !cleanPhone.matches("[0-9+\\- ]{6,25}")) {
            throw new IllegalArgumentException("Phone must be 6-25 characters: digits, spaces, + or -.");
        }
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, cleanName);
            s.setString(2, cleanLocation);
            s.setString(3, cleanPhone);
            if (id != null) {
                s.setInt(4, id);
            }
            if (s.executeUpdate() == 0) {
                throw new IllegalArgumentException("This department no longer exists. Refresh the list.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("A department with this name already exists.");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
