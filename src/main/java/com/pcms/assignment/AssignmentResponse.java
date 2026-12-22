package com.pcms.assignment;

import java.time.Instant;

public record AssignmentResponse(
        String id,
        String patientId,
        String visitId,
        String userId,
        String assignedBy,
        Instant assignedAt,
        Instant deactivatedAt,
        AssignmentStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static AssignmentResponse from(PatientAssignment assignment) {
        return new AssignmentResponse(
                assignment.getId(),
                assignment.getPatientId(),
                assignment.getVisitId(),
                assignment.getUserId(),
                assignment.getAssignedBy(),
                assignment.getAssignedAt(),
                assignment.getDeactivatedAt(),
                assignment.getStatus(),
                assignment.getCreatedAt(),
                assignment.getUpdatedAt()
        );
    }
}
