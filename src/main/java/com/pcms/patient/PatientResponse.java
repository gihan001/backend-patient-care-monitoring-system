package com.pcms.patient;

import java.time.Instant;
import java.time.LocalDate;

public record PatientResponse(
        String id,
        String patientId,
        String fullName,
        LocalDate dateOfBirth,
        Gender gender,
        String contactNumber,
        String address,
        String emergencyContact,
        PatientStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static PatientResponse from(Patient patient) {
        return new PatientResponse(
                patient.getId(),
                patient.getPatientId(),
                patient.getFullName(),
                patient.getDateOfBirth(),
                patient.getGender(),
                patient.getContactNumber(),
                patient.getAddress(),
                patient.getEmergencyContact(),
                patient.getStatus(),
                patient.getCreatedAt(),
                patient.getUpdatedAt()
        );
    }
}
