package com.pcms.patient;

import com.pcms.common.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<PatientResponse>> createPatient(
            @Valid @RequestBody CreatePatientRequest request
    ) {
        PatientResponse created = patientService.createPatient(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Patient registered successfully", created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<List<PatientResponse>>> getPatients(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String patientId
    ) {
        List<PatientResponse> patients = patientService.getPatients(name, patientId);
        return ResponseEntity.ok(ApiResponse.ok("Patients retrieved", patients));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<PatientResponse>> getPatientById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Patient retrieved", patientService.getPatientById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<PatientResponse>> updatePatient(
            @PathVariable String id,
            @Valid @RequestBody UpdatePatientRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Patient updated", patientService.updatePatient(id, request)));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<PatientResponse>> deactivatePatient(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Patient deactivated", patientService.deactivatePatient(id)));
    }
}
