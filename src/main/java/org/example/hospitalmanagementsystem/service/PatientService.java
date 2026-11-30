package org.example.hospitalmanagementsystem.service;

import org.example.hospitalmanagementsystem.dao.PatientDao;
import org.example.hospitalmanagementsystem.model.Patient;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Session;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class PatientService {

    public static final List<String> GENDERS = List.of("Male", "Female", "Other");
    public static final List<String> BLOOD_TYPES =
            List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Set<String> G = Set.copyOf(GENDERS);
    private static final Set<String> B = Set.copyOf(BLOOD_TYPES);

    private final PatientDao dao = new PatientDao();

    public List<Patient> search(String term) throws SQLException {
        Session.requireRole(Role.Administrator, Role.Receptionist, Role.Doctor);
        return term == null || term.isBlank() ? dao.findAll() : dao.search(term.trim());
    }

    public void add(Patient p) throws SQLException {
        Session.requireRole(Role.Administrator, Role.Receptionist);
        validate(p);
        try {
            dao.insert(clean(p));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("This email is already used by another patient.", e);
        }
    }

    public void update(Patient p) throws SQLException {
        Session.requireRole(Role.Administrator, Role.Receptionist);
        validate(p);
        try {
            dao.update(clean(p));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("This email is already used by another patient.", e);
        }
    }

    public void delete(int patientId) throws SQLException {
        Session.requireRole(Role.Administrator);
        try {
            dao.delete(patientId);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException(
                    "This patient cannot be deleted because appointments or medical records refer to them.", e);
        }
    }

    private void validate(Patient p) {
        if (blank(p.firstName()) || blank(p.lastName()))
            throw new IllegalArgumentException("First name and last name are required.");
        if (p.dateOfBirth() == null)
            throw new IllegalArgumentException("Date of birth is required.");
        if (p.dateOfBirth().isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Date of birth cannot be in the future.");
        if (p.gender() == null || !G.contains(p.gender()))
            throw new IllegalArgumentException("Please choose a gender.");
        if (!blank(p.bloodType()) && !B.contains(p.bloodType()))
            throw new IllegalArgumentException("Blood type is not valid.");
        if (!blank(p.email()) && !EMAIL.matcher(p.email().trim()).matches())
            throw new IllegalArgumentException("Email format is not valid (example: name@example.com).");
    }

    private Patient clean(Patient p) {
        return new Patient(p.patientId(), p.firstName().trim(), p.lastName().trim(),
                p.dateOfBirth(), p.gender(), n(p.phone()), n(p.email()), n(p.address()),
                blank(p.bloodType()) ? null : p.bloodType());
    }

    private String n(String s) { return blank(s) ? null : s.trim(); }

    private boolean blank(String s) { return s == null || s.isBlank(); }
}