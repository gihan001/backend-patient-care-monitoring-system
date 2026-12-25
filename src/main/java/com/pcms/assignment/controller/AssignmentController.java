
package com.pcms.assignment.controller;

import com.pcms.assignment.model.Assignment;
import com.pcms.assignment.service.AssignmentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/assignments")
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('DOCTOR')")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    // Create a new assignment
    @PostMapping
    public ResponseEntity<Assignment> createAssignment(
            @RequestBody Assignment assignment) {

        // Set today's date if assignedDate is empty
        if (assignment.getAssignedDate() == null ||
                assignment.getAssignedDate().isBlank()) {

            assignment.setAssignedDate(
                    LocalDate.now().toString()
            );
        }

        Assignment savedAssignment =
                assignmentService.createAssignment(assignment);

        return ResponseEntity.status(201).body(savedAssignment);
    }

    // Get all assignments
    @GetMapping
    public ResponseEntity<List<Assignment>> getAllAssignments() {
        return ResponseEntity.ok(
                assignmentService.getAllAssignments()
        );
    }

    // Get assignment by ID
    @GetMapping("/{id}")
    public ResponseEntity<Assignment> getAssignmentById(
            @PathVariable String id) {

        return assignmentService.getAssignmentById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Get assignments by patient ID
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<Assignment>> getAssignmentsByPatientId(
            @PathVariable String patientId) {

        return ResponseEntity.ok(
                assignmentService.getAssignmentsByPatientId(patientId)
        );
    }

    // Get assignments by staff ID
    @GetMapping("/staff/{staffId}")
    public ResponseEntity<List<Assignment>> getAssignmentsByStaffId(
            @PathVariable String staffId) {

        return ResponseEntity.ok(
                assignmentService.getAssignmentsByStaffId(staffId)
        );
    }

    // Delete assignment
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAssignment(
            @PathVariable String id) {

        assignmentService.deleteAssignment(id);

        return ResponseEntity.noContent().build();
    }
}
