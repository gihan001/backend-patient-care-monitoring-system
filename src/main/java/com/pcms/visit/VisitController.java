package com.pcms.visit;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/visits")
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PostMapping
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<VisitResponse>> admitPatient(
            @Valid @RequestBody CreateVisitRequest request
    ) {
        VisitResponse created = visitService.admitPatient(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Patient admitted successfully", created));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<VisitResponse>> getVisitById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Admission retrieved", visitService.getVisitById(id)));
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<List<VisitResponse>>> getPatientVisitHistory(
            @PathVariable String patientId
    ) {
        List<VisitResponse> visits = visitService.getPatientVisitHistory(patientId);
        return ResponseEntity.ok(ApiResponse.ok("Admission history retrieved", visits));
    }

    @GetMapping("/patient/{patientId}/active")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<VisitResponse>> getActiveVisit(
            @PathVariable String patientId
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Active admission retrieved", visitService.getActiveVisit(patientId)));
    }

    @PatchMapping("/{id}/discharge")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<VisitResponse>> dischargePatient(
            @PathVariable String id,
            @RequestBody(required = false) DischargeVisitRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Patient discharged successfully", visitService.dischargePatient(id, request)));
    }
}
