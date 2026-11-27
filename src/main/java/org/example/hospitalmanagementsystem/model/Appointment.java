package org.example.hospitalmanagementsystem.model;

import java.time.LocalDateTime;

public record Appointment(int id, int patientId, String patientName,
                          int doctorId, String doctorName,
                          LocalDateTime dateTime, String reason,
                          AppointmentStatus status, boolean hasRecord) {
}
