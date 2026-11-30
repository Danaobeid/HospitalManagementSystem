package org.example.hospitalmanagementsystem.model;
import java.time.LocalDate;
public record Patient(int patientId, String firstName, String lastName,
                      LocalDate dateOfBirth, String gender, String phone,
                      String email, String address, String bloodType)
{     public String fullName() { return firstName + " " + lastName; } }