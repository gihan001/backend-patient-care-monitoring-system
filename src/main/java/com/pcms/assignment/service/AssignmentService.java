
package com.pcms.assignment.service;

import com.pcms.assignment.model.Assignment;
import com.pcms.assignment.repository.AssignmentRepository;

import com.pcms.common.ConflictException;
import com.pcms.common.ResourceNotFoundException;

import com.pcms.user.User;
import com.pcms.user.UserService;

import com.pcms.visit.model.Visit;
import com.pcms.visit.service.VisitService;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final UserService userService;
    private final VisitService visitService;

    public AssignmentService(
            AssignmentRepository assignmentRepository,
            UserService userService,
            VisitService visitService) {

        this.assignmentRepository = assignmentRepository;
        this.userService = userService;
        this.visitService = visitService;
    }

    // Assign an active nurse to an admission
    public Assignment createAssignment(Assignment assignment) {

        // Validate visit ID
        Visit visit = visitService.getVisitById(
                assignment.getVisitId()
        ).orElseThrow(() ->
                new ResourceNotFoundException("Visit not found")
        );

        // Validate patient ID matches visit
        if (!visit.getPatientId().equals(assignment.getPatientId())) {
            throw new IllegalArgumentException(
                    "Patient ID does not match the visit"
            );
        }

        // Validate nurse account
        User nurse = userService.validateActiveNurse(
                assignment.getUserId()
        );

        // Check duplicate assignment
        boolean alreadyAssigned =
                assignmentRepository.existsByVisitIdAndUserIdAndRole(
                        assignment.getVisitId(),
                        assignment.getUserId(),
                        "NURSE"
                );

        if (alreadyAssigned) {
            throw new ConflictException(
                    "Nurse is already assigned to this admission"
            );
        }

        // Set assignment details
        assignment.setRole("NURSE");
        assignment.setStaffName(nurse.getFullName());
        assignment.setStaffId(nurse.getId());

        return assignmentRepository.save(assignment);
    }

    // Get all assignments
    public List<Assignment> getAllAssignments() {
        return assignmentRepository.findAll();
    }

    // Get assignment by ID
    public Optional<Assignment> getAssignmentById(String id) {
        return assignmentRepository.findById(id);
    }

    // Get assignments by patient ID
    public List<Assignment> getAssignmentsByPatientId(String patientId) {
        return assignmentRepository.findByPatientId(patientId);
    }

    // Get assignments by staff ID
    public List<Assignment> getAssignmentsByStaffId(String staffId) {
        return assignmentRepository.findByStaffId(staffId);
    }

    // Delete assignment
    public void deleteAssignment(String id) {
        assignmentRepository.deleteById(id);
    }
}
