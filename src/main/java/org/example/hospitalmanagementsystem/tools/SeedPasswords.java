package org.example.hospitalmanagementsystem.tools;

import org.example.hospitalmanagementsystem.database.DatabaseConnection;
import org.example.hospitalmanagementsystem.security.PasswordService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Map;

public class SeedPasswords {
    public static void main(String[] args) throws Exception {
        Map<String, String> demo = Map.of(
                "admin", "Admin@123",
                "receptionist", "Reception@123",
                "doctor1", "Doctor@123");
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE Users SET PasswordHash = ? WHERE Username = ?")) {
            for (var e : demo.entrySet()) {
                ps.setString(1, PasswordService.hash(e.getValue()));
                ps.setString(2, e.getKey());
                System.out.println(e.getKey() + " -> " + ps.executeUpdate());
            }
        }
    }
}