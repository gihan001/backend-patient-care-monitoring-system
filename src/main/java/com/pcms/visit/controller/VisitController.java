package com.pcms.visit.controller;

import com.pcms.visit.model.Visit;
import com.pcms.visit.service.VisitService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

@RestController
@RequestMapping("/api/v1/visits")
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('DOCTOR')")
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    // Admit a patient
   @PostMapping("/admit")
public ResponseEntity<Visit> admitPatient(@RequestBody Visit visit) {

    Visit savedVisit = visitService.admitPatient(visit);

    return ResponseEntity.status(201).body(savedVisit);
}

    // Get all visits
    @GetMapping
    public ResponseEntity<List<Visit>> getAllVisits() {
        return ResponseEntity.ok(visitService.getAllVisits());
    }

    // Get visit by ID
    @GetMapping("/{id}")
    public ResponseEntity<Visit> getVisitById(@PathVariable String id) {
        return visitService.getVisitById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Get patient visit history
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<Visit>> getPatientVisitHistory(
            @PathVariable String patientId) {

        return ResponseEntity.ok(
                visitService.getPatientVisitHistory(patientId)
        );
    }

    // Discharge a patient
    @PutMapping("/{id}/discharge")
    public ResponseEntity<Visit> dischargePatient(
            @PathVariable String id,
            @RequestParam String dischargeDate) {

        return visitService.dischargePatient(id, dischargeDate)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Delete a visit
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVisit(@PathVariable String id) {
        visitService.deleteVisit(id);
        return ResponseEntity.noContent().build();
    }
}