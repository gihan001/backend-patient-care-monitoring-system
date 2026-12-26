package com.pcms.vital;

import com.pcms.common.ApiResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vitals")
public class VitalSignController {

    private final VitalSignService vitalSignService;

    public VitalSignController(VitalSignService vitalSignService) {
        this.vitalSignService = vitalSignService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<VitalSignResponse>> recordVitalSign(
            @Valid @RequestBody RecordVitalSignRequest request
    ) {
        VitalSignResponse created = vitalSignService.recordVitalSign(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vital sign recorded successfully", created));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<VitalSignResponse>> getVitalSignById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Vital sign retrieved", vitalSignService.getVitalSignById(id)));
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<List<VitalSignResponse>>> getPatientVitalHistory(
            @PathVariable String patientId,
            @RequestParam(required = false) VitalSignType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        List<VitalSignResponse> history = vitalSignService.getPatientVitalHistory(patientId, type, from, to);
        return ResponseEntity.ok(ApiResponse.ok("Vital-sign history retrieved", history));
    }

    @GetMapping("/patient/{patientId}/latest")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE')")
    public ResponseEntity<ApiResponse<List<VitalSignResponse>>> getLatestVitalSigns(
            @PathVariable String patientId
    ) {
        List<VitalSignResponse> latest = vitalSignService.getLatestVitalSigns(patientId);
        return ResponseEntity.ok(ApiResponse.ok("Latest vital signs retrieved", latest));
    }
}
