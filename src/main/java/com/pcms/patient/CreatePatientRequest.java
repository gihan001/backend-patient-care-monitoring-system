package com.pcms.patient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreatePatientRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotNull @PastOrPresent LocalDate dateOfBirth,
        @NotNull Gender gender,
        @NotBlank @Pattern(regexp = "^[+0-9\\-()\\s]{7,20}$", message = "Contact number format is invalid") String contactNumber,
        @NotBlank @Size(min = 3, max = 250) String address,
        @NotBlank @Size(min = 3, max = 120) String emergencyContact
) {
}
