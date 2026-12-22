package com.pcms.visit;

import java.time.Instant;

public record VisitResponse(
        String id,
        String visitId,
        String patientId,
        Instant admissionDate,
        String admissionReason,
        VisitStatus status,
        Instant dischargeDate,
        String admittedBy,
        String dischargedBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static VisitResponse from(PatientVisit visit) {
        return new VisitResponse(
                visit.getId(),
                visit.getVisitId(),
                visit.getPatientId(),
                visit.getAdmissionDate(),
                visit.getAdmissionReason(),
                visit.getStatus(),
                visit.getDischargeDate(),
                visit.getAdmittedBy(),
                visit.getDischargedBy(),
                visit.getCreatedAt(),
                visit.getUpdatedAt()
        );
    }
}
