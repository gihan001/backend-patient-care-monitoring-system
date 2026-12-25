package com.pcms.vital;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record RecordVitalSignRequest(
        @NotBlank String patientId,
        @NotBlank String visitId,
        @NotNull VitalSignType type,
        Double value,
        Integer systolic,
        Integer diastolic,
        Instant measuredAt
) {
}
