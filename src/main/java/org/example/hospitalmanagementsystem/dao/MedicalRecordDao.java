package org.example.hospitalmanagementsystem.dao;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.model.AppointmentStatus;
import org.example.hospitalmanagementsystem.model.MedicalRecord;
import org.example.hospitalmanagementsystem.model.Option;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.model.User;
import org.example.hospitalmanagementsystem.security.Authorization;
import org.example.hospitalmanagementsystem.security.Session;
import org.example.hospitalmanagementsystem.service.Input;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Rules:
 * - Receptionists have no access.
 * - A doctor reads their own records, and the history of patients who have an appointment with them.
 * - A doctor creates and edits records only for their own appointments. Only the administrator deletes.
 * - Patient and doctor always come from the appointment, so the three references cannot disagree.
 * - One record per appointment; the appointment must have started and must not be cancelled.
 * - Creating a record marks the appointment Completed.
 */
public class MedicalRecordDao {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int TEXT_MAX = 5000;

    /** Patient and doctor: ID or part of the name. Empty filters mean "any". */
    public List<MedicalRecord> search(String patient, String doctor, String appointment) throws SQLException {
        User user = requireAccess();
        StringBuilder sql = new StringBuilder(
                "SELECT m.RecordID, m.PatientID, CONCAT(p.FirstName, ' ', p.LastName), m.DoctorID, "
                        + "CONCAT(d.FirstName, ' ', d.LastName), m.AppointmentID, a.AppointmentDate, m.RecordDate, "
                        + "m.Symptoms, m.Diagnosis, m.Treatment, m.Notes FROM MedicalRecord m "
                        + "JOIN Patient p ON p.PatientID = m.PatientID "
                        + "JOIN Doctor d ON d.DoctorID = m.DoctorID "
                        + "JOIN Appointment a ON a.AppointmentID = m.AppointmentID WHERE 1 = 1");
        List<Object> values = new ArrayList<>();
        if (user.getRole() == Role.Doctor) {
            sql.append(" AND (m.DoctorID = ? OR EXISTS (SELECT 1 FROM Appointment x "
                    + "WHERE x.PatientID = m.PatientID AND x.DoctorID = ? AND x.Status <> 'Cancelled'))");
            values.add(user.getDoctorId());
            values.add(user.getDoctorId());
        }
        person(sql, values, "p", "PatientID", patient);
        person(sql, values, "d", "DoctorID", doctor);
        if (appointment != null && !appointment.isBlank()) {
            if (!Input.isId(appointment)) {
                throw new IllegalArgumentException("The appointment ID must be a number.");
            }
            sql.append(" AND m.AppointmentID = ?");
            values.add(Integer.parseInt(appointment.trim()));
        }
        sql.append(" ORDER BY m.RecordDate DESC, m.RecordID DESC");

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < values.size(); i++) {
                s.setObject(i + 1, values.get(i));
            }
            List<MedicalRecord> result = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    result.add(new MedicalRecord(r.getInt(1), r.getInt(2), r.getString(3), r.getInt(4),
                            r.getString(5), r.getInt(6), r.getTimestamp(7).toLocalDateTime(),
                            r.getDate(8).toLocalDate(), r.getString(9), r.getString(10), r.getString(11),
                            r.getString(12)));
                }
            }
            return result;
        }
    }

    /** Appointments the current user may write a record for. */
    public List<Option> appointmentsWithoutRecord() throws SQLException {
        User user = requireAccess();
        boolean doctorOnly = user.getRole() == Role.Doctor;
        String sql = "SELECT a.AppointmentID, CONCAT(p.FirstName, ' ', p.LastName), a.AppointmentDate, "
                + "CONCAT(d.FirstName, ' ', d.LastName) FROM Appointment a "
                + "JOIN Patient p ON p.PatientID = a.PatientID JOIN Doctor d ON d.DoctorID = a.DoctorID "
                + "LEFT JOIN MedicalRecord m ON m.AppointmentID = a.AppointmentID "
                + "WHERE m.RecordID IS NULL AND a.Status <> 'Cancelled' AND a.AppointmentDate <= ?"
                + (doctorOnly ? " AND a.DoctorID = ?" : "") + " ORDER BY a.AppointmentDate DESC";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            if (doctorOnly) {
                s.setInt(2, user.getDoctorId());
            }
            List<Option> result = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    result.add(new Option(r.getInt(1), label(r.getString(2),
                            r.getTimestamp(3).toLocalDateTime(), r.getString(4))));
                }
            }
            return result;
        }
    }

    public static String label(String patient, LocalDateTime when, String doctor) {
        return patient + ", " + when.format(DATE_TIME) + ", Dr. " + doctor;
    }

    public void create(Integer appointmentId, LocalDate date, String symptoms,
                       String diagnosis, String treatment,
                       String notes) throws SQLException {

        Authorization.requireRole(Role.Doctor);

        User user = requireAccess();
        if (appointmentId == null) {
            throw new IllegalArgumentException("Choose the appointment this record belongs to.");
        }
        String[] text = texts(symptoms, diagnosis, treatment, notes);

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int patientId;
                int doctorId;
                LocalDateTime when;
                AppointmentStatus status;
                // FOR UPDATE: nobody can cancel or move the appointment while the record is saved.
                try (PreparedStatement s = c.prepareStatement("SELECT PatientID, DoctorID, AppointmentDate, Status "
                        + "FROM Appointment WHERE AppointmentID = ? FOR UPDATE")) {
                    s.setInt(1, appointmentId);
                    try (ResultSet r = s.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException("This appointment no longer exists. Refresh the list.");
                        }
                        patientId = r.getInt(1);
                        doctorId = r.getInt(2);
                        when = r.getTimestamp(3).toLocalDateTime();
                        status = AppointmentStatus.valueOf(r.getString(4));
                    }
                }
                requireOwner(user, doctorId);
                if (status == AppointmentStatus.Cancelled) {
                    throw new IllegalArgumentException("A cancelled appointment cannot have a medical record.");
                }
                if (when.isAfter(LocalDateTime.now())) {
                    throw new IllegalArgumentException("This appointment has not taken place yet.");
                }
                checkDate(date, when);

                try (PreparedStatement s = c.prepareStatement("INSERT INTO MedicalRecord (RecordDate, Symptoms, "
                        + "Diagnosis, Treatment, Notes, PatientID, DoctorID, AppointmentID) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                    bind(s, date, text);
                    s.setInt(6, patientId);
                    s.setInt(7, doctorId);
                    s.setInt(8, appointmentId);
                    s.executeUpdate();
                }
                try (PreparedStatement s = c.prepareStatement(
                        "UPDATE Appointment SET Status = 'Completed' WHERE AppointmentID = ?")) {
                    s.setInt(1, appointmentId);
                    s.executeUpdate();
                }
                c.commit();
            } catch (SQLIntegrityConstraintViolationException e) {
                c.rollback();
                throw new IllegalArgumentException("This appointment already has a medical record.", e);
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void update(int id, LocalDate date, String symptoms, String diagnosis, String treatment,
                       String notes) throws SQLException {
        Authorization.requireRole(Role.Doctor);

        User user = requireAccess();

        String[] text = texts(symptoms, diagnosis, treatment, notes);
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement s = c.prepareStatement("SELECT m.DoctorID, a.AppointmentDate FROM MedicalRecord m "
                    + "JOIN Appointment a ON a.AppointmentID = m.AppointmentID WHERE m.RecordID = ?")) {
                s.setInt(1, id);
                try (ResultSet r = s.executeQuery()) {
                    if (!r.next()) {
                        throw new IllegalArgumentException("This medical record no longer exists. Refresh the list.");
                    }
                    requireOwner(user, r.getInt(1));
                    checkDate(date, r.getTimestamp(2).toLocalDateTime());
                }
            }
            try (PreparedStatement s = c.prepareStatement("UPDATE MedicalRecord SET RecordDate = ?, Symptoms = ?, "
                    + "Diagnosis = ?, Treatment = ?, Notes = ? WHERE RecordID = ?")) {
                bind(s, date, text);
                s.setInt(6, id);
                s.executeUpdate();
            }
        }
    }

    public void delete(int id) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("DELETE FROM MedicalRecord WHERE RecordID = ?")) {
            s.setInt(1, id);
            if (s.executeUpdate() == 0) {
                throw new IllegalArgumentException("This medical record no longer exists. Refresh the list.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("This record cannot be deleted because other data refers to it.", e);
        }
    }

    private static User requireAccess() {
        Authorization.requireRole(Role.Administrator, Role.Doctor);
        User user = Session.getCurrentUser();
        if (user.getRole() == Role.Doctor && user.getDoctorId() == null) {
            throw new SecurityException("Your account is not linked to a doctor record.");
        }
        return user;
    }

    private static void requireOwner(User user, int doctorId) {
        if (user.getRole() == Role.Doctor && user.getDoctorId() != doctorId) {
            throw new SecurityException("You can only work on medical records for your own appointments.");
        }
    }

    private static void person(StringBuilder sql, List<Object> values, String table, String idColumn, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        if (Input.isId(text)) {
            sql.append(" AND ").append(table).append('.').append(idColumn).append(" = ?");
            values.add(Integer.parseInt(text.trim()));
        } else {
            sql.append(" AND CONCAT(").append(table).append(".FirstName, ' ', ")
                    .append(table).append(".LastName) LIKE ?");
            values.add("%" + text.trim() + "%");
        }
    }

    private static String[] texts(String symptoms, String diagnosis, String treatment, String notes) {
        return new String[]{
                Input.required(symptoms, "Symptoms", TEXT_MAX),
                Input.required(diagnosis, "Diagnosis", TEXT_MAX),
                Input.optional(treatment, "Treatment", TEXT_MAX),
                Input.optional(notes, "Notes", TEXT_MAX)};
    }

    private static void checkDate(LocalDate date, LocalDateTime appointment) {
        if (date == null) {
            throw new IllegalArgumentException("Record date is required.");
        }
        if (date.isAfter(LocalDate.now()) || date.isBefore(appointment.toLocalDate())) {
            throw new IllegalArgumentException("The record date must be between the appointment date ("
                    + appointment.toLocalDate() + ") and today.");
        }
    }

    private static void bind(PreparedStatement s, LocalDate date, String[] text) throws SQLException {
        s.setDate(1, Date.valueOf(date));
        for (int i = 0; i < text.length; i++) {
            s.setString(i + 2, text[i]);
        }
    }
}
