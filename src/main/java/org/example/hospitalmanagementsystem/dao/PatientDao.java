package org.example.hospitalmanagementsystem.dao;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.model.Patient;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PatientDao {

    private static final String SELECT =
            "SELECT PatientID, FirstName, LastName, DateOfBirth, Gender, Phone, Email, Address, BloodType "
                    + "FROM Patient ";

    public List<Patient> findAll() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "ORDER BY PatientID")) {
            return read(ps);
        }
    }

    public List<Patient> search(String term) throws SQLException {
        String sql = SELECT + "WHERE CAST(PatientID AS CHAR) = ? OR FirstName LIKE ? "
                + "OR LastName LIKE ? OR CONCAT(FirstName,' ',LastName) LIKE ? ORDER BY PatientID";
        String like = "%" + term + "%";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, term);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            return read(ps);
        }
    }

    public void insert(Patient p) throws SQLException {
        String sql = "INSERT INTO Patient (FirstName, LastName, DateOfBirth, Gender, Phone, Email, Address, BloodType) "
                + "VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            ps.executeUpdate();
        }
    }

    public void update(Patient p) throws SQLException {
        String sql = "UPDATE Patient SET FirstName=?, LastName=?, DateOfBirth=?, Gender=?, Phone=?, "
                + "Email=?, Address=?, BloodType=? WHERE PatientID=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            ps.setInt(9, p.patientId());
            ps.executeUpdate();
        }
    }

    public void delete(int patientId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM Patient WHERE PatientID = ?")) {
            ps.setInt(1, patientId);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Patient p) throws SQLException {
        ps.setString(1, p.firstName());
        ps.setString(2, p.lastName());
        ps.setDate(3, Date.valueOf(p.dateOfBirth()));
        ps.setString(4, p.gender());
        ps.setString(5, p.phone());
        ps.setString(6, p.email());
        ps.setString(7, p.address());
        ps.setString(8, p.bloodType());
    }

    private List<Patient> read(PreparedStatement ps) throws SQLException {
        List<Patient> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Patient(rs.getInt("PatientID"), rs.getString("FirstName"),
                        rs.getString("LastName"), rs.getDate("DateOfBirth").toLocalDate(),
                        rs.getString("Gender"), rs.getString("Phone"), rs.getString("Email"),
                        rs.getString("Address"), rs.getString("BloodType")));
            }
        }
        return list;
    }
}