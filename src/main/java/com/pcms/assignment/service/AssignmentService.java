package com.pcms.assignment.service;

import com.pcms.assignment.model.Assignment;
import com.pcms.assignment.repository.AssignmentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;

    public AssignmentService(AssignmentRepository assignmentRepository) {
        this.assignmentRepository = assignmentRepository;
    }

    // Assign a doctor or nurse to a patient
    public Assignment createAssignment(Assignment assignment) {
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