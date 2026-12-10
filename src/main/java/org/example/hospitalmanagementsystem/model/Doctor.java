package org.example.hospitalmanagementsystem.model;

public record Doctor(int id, String firstName, String lastName, String specialization,
                     String phone, String email, int departmentId, String departmentName) {
    public String fullName() {
        return firstName + " " + lastName;
    }
}
