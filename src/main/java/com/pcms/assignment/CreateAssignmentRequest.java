package com.pcms.assignment;

import jakarta.validation.constraints.NotBlank;

public record CreateAssignmentRequest(
        @NotBlank String patientId,
        @NotBlank String visitId,
        @NotBlank String userId
) {
}
