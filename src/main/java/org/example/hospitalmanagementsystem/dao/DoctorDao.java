package org.example.hospitalmanagementsystem.dao;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.model.Doctor;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Authorization;
import org.example.hospitalmanagementsystem.service.Input;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/** Administrators manage doctors; receptionists can only view and search them. */
public class DoctorDao {

    private static final int DUPLICATE_KEY = 1062;

    /** Finds by exact ID or part of the name or specialization. A null department means "any". */
    public List<Doctor> search(String text, Integer departmentId) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist);
        String sql = "SELECT d.DoctorID, d.FirstName, d.LastName, d.Specialization, d.Phone, d.Email, "
                + "d.DepartmentID, p.DepartmentName FROM Doctor d "
                + "JOIN Department p ON p.DepartmentID = d.DepartmentID "
                + "WHERE (CAST(d.DoctorID AS CHAR) = ? OR CONCAT(d.FirstName, ' ', d.LastName) LIKE ? "
                + "OR d.Specialization LIKE ?)"
                + (departmentId == null ? "" : " AND d.DepartmentID = ?")
                + " ORDER BY d.DoctorID";
        String term = text == null ? "" : text.trim();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, term);
            s.setString(2, "%" + term + "%");
            s.setString(3, "%" + term + "%");
            if (departmentId != null) {
                s.setInt(4, departmentId);
            }
            List<Doctor> result = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    result.add(new Doctor(r.getInt(1), r.getString(2), r.getString(3), r.getString(4),
                            r.getString(5), r.getString(6), r.getInt(7), r.getString(8)));
                }
            }
            return result;
        }
    }

    public void add(String firstName, String lastName, String specialization, String phone, String email,
                    Integer departmentId) throws SQLException {
        save("INSERT INTO Doctor (FirstName, LastName, Specialization, Phone, Email, DepartmentID) "
                + "VALUES (?, ?, ?, ?, ?, ?)", null, firstName, lastName, specialization, phone, email, departmentId);
    }

    public void update(int id, String firstName, String lastName, String specialization, String phone,
                       String email, Integer departmentId) throws SQLException {
        save("UPDATE Doctor SET FirstName = ?, LastName = ?, Specialization = ?, Phone = ?, Email = ?, "
                        + "DepartmentID = ? WHERE DoctorID = ?",
                id, firstName, lastName, specialization, phone, email, departmentId);
    }

    public void delete(int id) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("DELETE FROM Doctor WHERE DoctorID = ?")) {
            s.setInt(1, id);
            if (s.executeUpdate() == 0) {
                throw new IllegalArgumentException("This doctor no longer exists. Refresh the list.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("This doctor cannot be deleted because appointments, "
                    + "medical records or a user account refer to them.", e);
        }
    }

    private void save(String sql, Integer id, String firstName, String lastName, String specialization,
                      String phone, String email, Integer departmentId) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        String first = Input.required(firstName, "First name", 50);
        String last = Input.required(lastName, "Last name", 50);
        String special = Input.required(specialization, "Specialization", 100);
        String cleanPhone = Input.phone(phone);
        String cleanEmail = Input.email(email);
        if (departmentId == null) {
            throw new IllegalArgumentException("Choose a department.");
        }
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, first);
            s.setString(2, last);
            s.setString(3, special);
            s.setString(4, cleanPhone);
            s.setString(5, cleanEmail);
            s.setInt(6, departmentId);
            if (id != null) {
                s.setInt(7, id);
            }
            if (s.executeUpdate() == 0) {
                throw new IllegalArgumentException("This doctor no longer exists. Refresh the list.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException(e.getErrorCode() == DUPLICATE_KEY
                    ? "This email is already used by another doctor."
                    : "The selected department no longer exists. Refresh and try again.", e);
        }
    }
}
