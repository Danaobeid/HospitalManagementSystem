package org.example.hospitalmanagementsystem.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record MedicalRecord(int id, int patientId, String patientName, int doctorId, String doctorName,
                            int appointmentId, LocalDateTime appointmentDate, LocalDate date,
                            String symptoms, String diagnosis, String treatment, String notes) {
}
