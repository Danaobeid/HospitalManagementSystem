package org.example.hospitalmanagementsystem.dao;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.model.Appointment;
import org.example.hospitalmanagementsystem.model.AppointmentStatus;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.security.Authorization;
import org.example.hospitalmanagementsystem.security.Session;
import org.example.hospitalmanagementsystem.service.Input;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Rules:
 * - A new appointment is Scheduled and in the future. A changed date must also be in the future.
 * - A future appointment cannot be Completed.
 * - A doctor cannot have two non-cancelled appointments at the same date and time.
 * - With a medical record: patient, doctor and date are locked, status is Completed, no delete.
 * - Doctors only view their own appointments. Only the administrator deletes.
 */
public class AppointmentDao {

    /** Every filter is optional (null or empty means "any"). Patient and doctor: ID or part of the name. */
    public List<Appointment> search(String patient, String doctor, LocalDate date,
                                    AppointmentStatus status) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist, Role.Doctor);
        User user = Session.getCurrentUser();

        StringBuilder sql = new StringBuilder(
                "SELECT a.AppointmentID, a.PatientID, CONCAT(p.FirstName, ' ', p.LastName), "
                        + "a.DoctorID, CONCAT(d.FirstName, ' ', d.LastName), "
                        + "a.AppointmentDate, a.Reason, a.Status, m.RecordID "
                        + "FROM Appointment a "
                        + "JOIN Patient p ON p.PatientID = a.PatientID "
                        + "JOIN Doctor d ON d.DoctorID = a.DoctorID "
                        + "LEFT JOIN MedicalRecord m ON m.AppointmentID = a.AppointmentID "
                        + "WHERE 1 = 1");
        List<Object> values = new ArrayList<>();

        if (user.getRole() == Role.Doctor) {
            if (user.getDoctorId() == null) {
                throw new SecurityException("Your account is not linked to a doctor record.");
            }
            sql.append(" AND a.DoctorID = ?");
            values.add(user.getDoctorId());
        }
        if (Input.isId(patient)) {
            sql.append(" AND a.PatientID = ?");
            values.add(Integer.parseInt(patient.trim()));
        } else if (patient != null && !patient.isBlank()) {
            sql.append(" AND CONCAT(p.FirstName, ' ', p.LastName) LIKE ?");
            values.add("%" + patient.trim() + "%");
        }
        if (Input.isId(doctor)) {
            sql.append(" AND a.DoctorID = ?");
            values.add(Integer.parseInt(doctor.trim()));
        } else if (doctor != null && !doctor.isBlank()) {
            sql.append(" AND CONCAT(d.FirstName, ' ', d.LastName) LIKE ?");
            values.add("%" + doctor.trim() + "%");
        }
        if (date != null) {
            sql.append(" AND DATE(a.AppointmentDate) = ?");
            values.add(java.sql.Date.valueOf(date));
        }
        if (status != null) {
            sql.append(" AND a.Status = ?");
            values.add(status.name());
        }
        sql.append(" ORDER BY a.AppointmentDate DESC");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < values.size(); i++) {
                s.setObject(i + 1, values.get(i));
            }
            List<Appointment> result = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    int id = r.getInt(1);
                    int patientId = r.getInt(2);
                    String patientName = r.getString(3);
                    int doctorId = r.getInt(4);
                    String doctorName = r.getString(5);
                    LocalDateTime when = r.getTimestamp(6).toLocalDateTime();
                    String reason = r.getString(7);
                    AppointmentStatus state = AppointmentStatus.valueOf(r.getString(8));
                    r.getInt(9);
                    boolean hasRecord = !r.wasNull();
                    result.add(new Appointment(id, patientId, patientName, doctorId, doctorName,
                            when, reason, state, hasRecord));
                }
            }
            return result;
        }
    }

    public List<Option> patients() throws SQLException {
        return options("SELECT PatientID, CONCAT(FirstName, ' ', LastName) FROM Patient "
                + "ORDER BY FirstName, LastName");
    }

    public List<Option> doctors() throws SQLException {
        return options("SELECT DoctorID, CONCAT(FirstName, ' ', LastName) FROM Doctor "
                + "ORDER BY FirstName, LastName");
    }

    private List<Option> options(String sql) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql);
             ResultSet r = s.executeQuery()) {
            List<Option> result = new ArrayList<>();
            while (r.next()) {
                result.add(new Option(r.getInt(1), r.getString(2)));
            }
            return result;
        }
    }

    public void create(Integer patientId, Integer doctorId, LocalDateTime when, String reason)
            throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist);
        String cleanReason = validate(patientId, doctorId, when, reason);
        requireFuture(when);

        try (Connection c = DatabaseConnection.getConnection()) {
            requireExists(c, "SELECT 1 FROM Patient WHERE PatientID = ?", patientId, "patient");
            requireExists(c, "SELECT 1 FROM Doctor WHERE DoctorID = ?", doctorId, "doctor");
            requireFree(c, doctorId, when, 0);
            try (PreparedStatement s = c.prepareStatement(
                    "INSERT INTO Appointment (PatientID, DoctorID, AppointmentDate, Reason, Status) "
                            + "VALUES (?, ?, ?, ?, 'Scheduled')")) {
                s.setInt(1, patientId);
                s.setInt(2, doctorId);
                s.setTimestamp(3, Timestamp.valueOf(when));
                s.setString(4, cleanReason);
                s.executeUpdate();
            } catch (SQLIntegrityConstraintViolationException e) {
                throw new IllegalArgumentException("The patient or doctor no longer exists. Refresh and try again.");
            }
        }
    }

    /** Saves details and status together. */
    public void update(int id, Integer patientId, Integer doctorId, LocalDateTime when, String reason,
                       AppointmentStatus status) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist);
        String cleanReason = validate(patientId, doctorId, when, reason);
        if (status == null) {
            throw new IllegalArgumentException("Choose a status.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            int oldPatient;
            int oldDoctor;
            LocalDateTime oldWhen;
            try (PreparedStatement s = c.prepareStatement(
                    "SELECT PatientID, DoctorID, AppointmentDate FROM Appointment WHERE AppointmentID = ?")) {
                s.setInt(1, id);
                try (ResultSet r = s.executeQuery()) {
                    if (!r.next()) {
                        throw new IllegalArgumentException("This appointment no longer exists. Refresh the list.");
                    }
                    oldPatient = r.getInt(1);
                    oldDoctor = r.getInt(2);
                    oldWhen = r.getTimestamp(3).toLocalDateTime();
                }
            }
            boolean moved = !when.equals(oldWhen);

            if (hasRecord(c, id)) {
                if (oldPatient != patientId || oldDoctor != doctorId || moved) {
                    throw new IllegalArgumentException(
                            "This appointment has a medical record, so patient, doctor and date cannot change.");
                }
                if (status != AppointmentStatus.Completed) {
                    throw new IllegalArgumentException(
                            "This appointment has a medical record, so its status must be Completed.");
                }
            }
            if (moved) {
                requireFuture(when);
            }
            if (status == AppointmentStatus.Completed && when.isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException("A future appointment cannot be marked Completed.");
            }
            requireExists(c, "SELECT 1 FROM Patient WHERE PatientID = ?", patientId, "patient");
            requireExists(c, "SELECT 1 FROM Doctor WHERE DoctorID = ?", doctorId, "doctor");
            if (status != AppointmentStatus.Cancelled) {
                requireFree(c, doctorId, when, id);
            }

            try (PreparedStatement s = c.prepareStatement(
                    "UPDATE Appointment SET PatientID = ?, DoctorID = ?, AppointmentDate = ?, "
                            + "Reason = ?, Status = ? WHERE AppointmentID = ?")) {
                s.setInt(1, patientId);
                s.setInt(2, doctorId);
                s.setTimestamp(3, Timestamp.valueOf(when));
                s.setString(4, cleanReason);
                s.setString(5, status.name());
                s.setInt(6, id);
                s.executeUpdate();
            }
        }
    }

    public void delete(int id) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        String linked = "This appointment has a medical record and cannot be deleted.";
        try (Connection c = DatabaseConnection.getConnection()) {
            if (hasRecord(c, id)) {
                throw new IllegalArgumentException(linked);
            }
            try (PreparedStatement s = c.prepareStatement("DELETE FROM Appointment WHERE AppointmentID = ?")) {
                s.setInt(1, id);
                if (s.executeUpdate() == 0) {
                    throw new IllegalArgumentException("This appointment no longer exists. Refresh the list.");
                }
            } catch (SQLIntegrityConstraintViolationException e) {
                throw new IllegalArgumentException(linked);
            }
        }
    }

    private String validate(Integer patientId, Integer doctorId, LocalDateTime when, String reason) {
        if (patientId == null || doctorId == null || when == null) {
            throw new IllegalArgumentException("Patient, doctor, date and time are required.");
        }
        String clean = reason == null || reason.isBlank() ? null : reason.trim();
        if (clean != null && clean.length() > 255) {
            throw new IllegalArgumentException("Reason can be at most 255 characters.");
        }
        return clean;
    }

    private void requireFuture(LocalDateTime when) {
        if (!when.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Choose a date and time in the future.");
        }
    }

    private void requireExists(Connection c, String sql, int id, String what) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, id);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) {
                    throw new IllegalArgumentException("The selected " + what + " does not exist.");
                }
            }
        }
    }

    private void requireFree(Connection c, int doctorId, LocalDateTime when, int ignoreId) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(
                "SELECT 1 FROM Appointment WHERE DoctorID = ? AND AppointmentDate = ? "
                        + "AND Status <> 'Cancelled' AND AppointmentID <> ?")) {
            s.setInt(1, doctorId);
            s.setTimestamp(2, Timestamp.valueOf(when));
            s.setInt(3, ignoreId);
            try (ResultSet r = s.executeQuery()) {
                if (r.next()) {
                    throw new IllegalArgumentException("This doctor already has an appointment at that time.");
                }
            }
        }
    }

    private boolean hasRecord(Connection c, int appointmentId) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM MedicalRecord WHERE AppointmentID = ?")) {
            s.setInt(1, appointmentId);
            try (ResultSet r = s.executeQuery()) {
                return r.next();
            }
        }
    }
}
