package com.pcms.visit;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateVisitRequest(
        @NotBlank String patientId,
        @NotBlank @Size(min = 3, max = 300) String admissionReason,
        Instant admissionDate
) {
}
