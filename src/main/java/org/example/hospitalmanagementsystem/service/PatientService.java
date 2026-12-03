package org.example.hospitalmanagementsystem.service;

import org.example.hospitalmanagementsystem.dao.PatientDao;
import org.example.hospitalmanagementsystem.model.Patient;
import org.example.hospitalmanagementsystem.model.Role;
import org.example.hospitalmanagementsystem.security.Authorization;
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
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s]{5,25}$");
    private static final Set<String> G = Set.copyOf(GENDERS);
    private static final Set<String> B = Set.copyOf(BLOOD_TYPES);

    private final PatientDao dao = new PatientDao();

    public List<Patient> search(String term) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist, Role.Doctor);
        List<Patient> list = (term == null || term.isBlank())
                ? dao.findAll() : dao.search(term.trim());
        if (Session.getCurrentUser().getRole() == Role.Doctor) {
            return list.stream().map(this::careView).toList();
        }
        return list;
    }

    public void add(Patient p) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist);
        validate(p);
        try {
            dao.insert(clean(p));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("This email is already used by another patient.", e);
        }
    }

    public void update(Patient p) throws SQLException {
        Authorization.requireRole(Role.Administrator, Role.Receptionist);
        if (p.patientId() <= 0)
            throw new IllegalArgumentException("Select a patient from the table first.");
        validate(p);
        try {
            dao.update(clean(p));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("This email is already used by another patient.", e);
        }
    }

    public void delete(int patientId) throws SQLException {
        Authorization.requireRole(Role.Administrator);
        try {
            dao.delete(patientId);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException(
                    "This patient cannot be deleted because appointments or medical records refer to them.", e);
        }
    }

    // Doctors see only what is needed for care: no phone, email or address.
    private Patient careView(Patient p) {
        return new Patient(p.patientId(), p.firstName(), p.lastName(),
                p.dateOfBirth(), p.gender(), null, null, null, p.bloodType());
    }

    private void validate(Patient p) {
        if (blank(p.firstName()) || blank(p.lastName()))
            throw new IllegalArgumentException("First name and last name are required.");
        max(p.firstName(), 50, "First name");
        max(p.lastName(), 50, "Last name");
        if (p.dateOfBirth() == null)
            throw new IllegalArgumentException("Date of birth is required.");
        if (p.dateOfBirth().isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Date of birth cannot be in the future.");
        if (p.gender() == null || !G.contains(p.gender()))
            throw new IllegalArgumentException("Please choose a gender.");
        if (!blank(p.bloodType()) && !B.contains(p.bloodType()))
            throw new IllegalArgumentException("Blood type is not valid.");
        if (!blank(p.email())) {
            if (!EMAIL.matcher(p.email().trim()).matches())
                throw new IllegalArgumentException("Email format is not valid (example: name@example.com).");
            max(p.email(), 120, "Email");
        }
        if (!blank(p.phone()) && !PHONE.matcher(p.phone().trim()).matches())
            throw new IllegalArgumentException(
                    "Phone may contain digits, +, - and spaces only (5 to 25 characters).");
        max(p.address(), 255, "Address");
    }

    private void max(String s, int n, String label) {
        if (s != null && s.trim().length() > n)
            throw new IllegalArgumentException(label + " must be at most " + n + " characters.");
    }

    private Patient clean(Patient p) {
        return new Patient(p.patientId(), p.firstName().trim(), p.lastName().trim(),
                p.dateOfBirth(), p.gender(), n(p.phone()), n(p.email()), n(p.address()),
                blank(p.bloodType()) ? null : p.bloodType());
    }

    private String n(String s) { return blank(s) ? null : s.trim(); }

    private boolean blank(String s) { return s == null || s.isBlank(); }
}