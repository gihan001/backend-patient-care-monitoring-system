package com.pcms.vital;

import java.time.Instant;

public record VitalSignResponse(
        String id,
        String patientId,
        String visitId,
        String recordedBy,
        VitalSignType type,
        Double value,
        Integer systolic,
        Integer diastolic,
        String unit,
        Instant measuredAt,
        Instant recordedAt,
        VitalSignStatus status,
        Instant updatedAt
) {
    public static VitalSignResponse from(VitalSign vital) {
        return new VitalSignResponse(
                vital.getId(),
                vital.getPatientId(),
                vital.getVisitId(),
                vital.getRecordedBy(),
                vital.getType(),
                vital.getValue(),
                vital.getSystolic(),
                vital.getDiastolic(),
                vital.getUnit(),
                vital.getMeasuredAt(),
                vital.getRecordedAt(),
                vital.getStatus(),
                vital.getUpdatedAt()
        );
    }
}
