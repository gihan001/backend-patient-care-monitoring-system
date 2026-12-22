package com.pcms.patient;

import com.pcms.assignment.AssignmentStatus;
import com.pcms.assignment.PatientAssignment;
import com.pcms.assignment.PatientAssignmentRepository;
import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.common.ResourceNotFoundException;
import com.pcms.security.SecurityUtils;
import com.pcms.user.Role;
import com.pcms.visit.PatientVisitRepository;
import com.pcms.visit.VisitStatus;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientVisitRepository visitRepository;
    private final PatientAssignmentRepository assignmentRepository;

    public PatientService(
            PatientRepository patientRepository,
            PatientVisitRepository visitRepository,
            PatientAssignmentRepository assignmentRepository
    ) {
        this.patientRepository = patientRepository;
        this.visitRepository = visitRepository;
        this.assignmentRepository = assignmentRepository;
    }

    public PatientResponse createPatient(CreatePatientRequest request) {
        Patient patient = new Patient();
        patient.setPatientId(generateUniquePatientId());
        patient.setFullName(request.fullName().trim());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setContactNumber(request.contactNumber().trim());
        patient.setAddress(request.address().trim());
        patient.setEmergencyContact(request.emergencyContact().trim());
        patient.setStatus(PatientStatus.ACTIVE);

        return PatientResponse.from(patientRepository.save(patient));
    }

    public List<PatientResponse> getPatients(String name, String patientId) {
        Role currentRole = SecurityUtils.getCurrentRole();
        String currentUserId = SecurityUtils.getCurrentUserId();

        String normalizedPatientId = (patientId != null && !patientId.isBlank())
                ? patientId.trim().toUpperCase()
                : null;
        String normalizedName = (name != null && !name.isBlank())
                ? name.trim()
                : null;

        List<Patient> patients;

        if (currentRole == Role.NURSE) {
            Set<String> assignedPatientIds = assignmentRepository
                    .findByUserIdAndStatus(currentUserId, AssignmentStatus.ACTIVE)
                    .stream()
                    .map(PatientAssignment::getPatientId)
                    .collect(Collectors.toSet());

            if (assignedPatientIds.isEmpty()) {
                return List.of();
            }

            if (normalizedPatientId != null) {
                patients = patientRepository.findByPatientIdAndIdIn(normalizedPatientId, assignedPatientIds)
                        .map(List::of)
                        .orElse(List.of());
            } else if (normalizedName != null) {
                patients = patientRepository.findByIdInAndFullNameContainingIgnoreCase(assignedPatientIds, normalizedName);
            } else {
                patients = patientRepository.findByIdIn(assignedPatientIds);
            }
        } else {
            if (normalizedPatientId != null) {
                patients = patientRepository.findByPatientId(normalizedPatientId)
                        .map(List::of)
                        .orElse(List.of());
            } else if (normalizedName != null) {
                patients = patientRepository.findByFullNameContainingIgnoreCase(normalizedName);
            } else {
                patients = patientRepository.findAll();
            }
        }

        if (normalizedPatientId != null && normalizedName != null) {
            String lowerName = normalizedName.toLowerCase();
            patients = patients.stream()
                    .filter(p -> p.getFullName() != null && p.getFullName().toLowerCase().contains(lowerName))
                    .toList();
        }

        return patients.stream()
                .map(PatientResponse::from)
                .toList();
    }

    public PatientResponse getPatientById(String id) {
        Patient patient = findPatientOrThrow(id);
        enforceReadWriteAccess(patient.getId());
        return PatientResponse.from(patient);
    }

    public PatientResponse updatePatient(String id, UpdatePatientRequest request) {
        Patient patient = findPatientOrThrow(id);
        enforceReadWriteAccess(patient.getId());

        patient.setFullName(request.fullName().trim());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setContactNumber(request.contactNumber().trim());
        patient.setAddress(request.address().trim());
        patient.setEmergencyContact(request.emergencyContact().trim());

        return PatientResponse.from(patientRepository.save(patient));
    }

    public PatientResponse deactivatePatient(String id) {
        Patient patient = findPatientOrThrow(id);

        if (visitRepository.existsByPatientIdAndStatus(patient.getId(), VisitStatus.ADMITTED)) {
            throw new ConflictException("Cannot deactivate a patient with an active admission. Discharge the patient first.");
        }

        patient.setStatus(PatientStatus.INACTIVE);
        return PatientResponse.from(patientRepository.save(patient));
    }

    private Patient findPatientOrThrow(String id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
    }

    private void enforceReadWriteAccess(String patientId) {
        if (SecurityUtils.getCurrentRole() == Role.NURSE) {
            String currentUserId = SecurityUtils.getCurrentUserId();
            boolean assigned = assignmentRepository.existsByPatientIdAndUserIdAndStatus(
                    patientId,
                    currentUserId,
                    AssignmentStatus.ACTIVE
            );
            if (!assigned) {
                throw new ForbiddenActionException("You are not assigned to this patient");
            }
        }
    }

    private String generateUniquePatientId() {
        String candidate;
        do {
            candidate = "PAT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (patientRepository.existsByPatientId(candidate));
        return candidate;
    }
}
