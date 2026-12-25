package com.pcms.patient.controller;

import com.pcms.patient.model.Patient;
import com.pcms.patient.service.PatientService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/v1/patients")
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('DOCTOR')")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    // Register a new patient
  @PostMapping
public ResponseEntity<Patient> createPatient(@RequestBody Patient patient) {

    Patient savedPatient = patientService.savePatient(patient);

    return ResponseEntity.status(201).body(savedPatient);
}

    // Get all patients
    @GetMapping
    public ResponseEntity<List<Patient>> getAllPatients() {
        return ResponseEntity.ok(patientService.getAllPatients());
    }

    // Search patients by name or patient ID
@GetMapping("/search")
public ResponseEntity<List<Patient>> searchPatients(
        @RequestParam String keyword) {

    return ResponseEntity.ok(
            patientService.searchPatients(keyword)
    );
}
    // Get patient by ID
    @GetMapping("/{id}")
    public ResponseEntity<Patient> getPatientById(@PathVariable String id) {
        return patientService.getPatientById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }


    // Update patient details
    @PutMapping("/{id}")
    public ResponseEntity<Patient> updatePatient(
            @PathVariable String id,
            @RequestBody Patient updatedPatient) {

        return patientService.updatePatient(id, updatedPatient)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Delete patient
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePatient(@PathVariable String id) {
        patientService.deletePatient(id);
        return ResponseEntity.noContent().build();
    }
}