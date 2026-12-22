package com.pcms.visit;

import com.pcms.assignment.AssignmentStatus;
import com.pcms.assignment.PatientAssignment;
import com.pcms.assignment.PatientAssignmentRepository;
import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.common.ResourceNotFoundException;
import com.pcms.patient.Patient;
import com.pcms.patient.PatientRepository;
import com.pcms.patient.PatientStatus;
import com.pcms.security.SecurityUtils;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class VisitService {

    private final PatientVisitRepository visitRepository;
    private final PatientRepository patientRepository;
    private final PatientAssignmentRepository assignmentRepository;

    public VisitService(
            PatientVisitRepository visitRepository,
            PatientRepository patientRepository,
            PatientAssignmentRepository assignmentRepository
    ) {
        this.visitRepository = visitRepository;
        this.patientRepository = patientRepository;
        this.assignmentRepository = assignmentRepository;
    }

    public VisitResponse admitPatient(CreateVisitRequest request) {
        String currentUserId = SecurityUtils.getCurrentUserId();

        Patient patient = patientRepository.findById(request.patientId().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        if (patient.getStatus() != PatientStatus.ACTIVE) {
            throw new ConflictException("Cannot admit an inactive patient");
        }

        if (visitRepository.existsByPatientIdAndStatus(patient.getId(), VisitStatus.ADMITTED)) {
            throw new ConflictException("Patient already has an active admission");
        }

        Instant admissionDate = request.admissionDate() != null ? request.admissionDate() : Instant.now();

        PatientVisit visit = new PatientVisit();
        visit.setVisitId(generateUniqueVisitId());
        visit.setPatientId(patient.getId());
        visit.setAdmissionDate(admissionDate);
        visit.setAdmissionReason(request.admissionReason().trim());
        visit.setStatus(VisitStatus.ADMITTED);
        visit.setAdmittedBy(currentUserId);

        PatientVisit savedVisit = visitRepository.save(visit);

        // Automatically assign the admitting doctor so they can immediately manage the admission
        PatientAssignment doctorAssignment = new PatientAssignment();
        doctorAssignment.setPatientId(patient.getId());
        doctorAssignment.setVisitId(savedVisit.getId());
        doctorAssignment.setUserId(currentUserId);
        doctorAssignment.setAssignedBy(currentUserId);
        doctorAssignment.setAssignedAt(Instant.now());
        doctorAssignment.setStatus(AssignmentStatus.ACTIVE);
        assignmentRepository.save(doctorAssignment);

        return VisitResponse.from(savedVisit);
    }

    public VisitResponse getVisitById(String id) {
        PatientVisit visit = findVisitOrThrow(id);
        enforceVisitReadAccess(visit.getId());
        return VisitResponse.from(visit);
    }

    public List<VisitResponse> getPatientVisitHistory(String patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found");
        }

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!assignmentRepository.existsByPatientIdAndUserId(patientId, currentUserId)) {
            throw new ForbiddenActionException("You do not have access to this patient's admissions");
        }

        return visitRepository.findByPatientIdOrderByAdmissionDateDesc(patientId).stream()
                .map(VisitResponse::from)
                .toList();
    }

    public VisitResponse getActiveVisit(String patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found");
        }

        PatientVisit activeVisit = visitRepository.findByPatientIdAndStatus(patientId, VisitStatus.ADMITTED)
                .orElseThrow(() -> new ResourceNotFoundException("No active admission found for this patient"));

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!assignmentRepository.existsByVisitIdAndUserIdAndStatus(activeVisit.getId(), currentUserId, AssignmentStatus.ACTIVE)) {
            throw new ForbiddenActionException("You are not assigned to this patient's active admission");
        }

        return VisitResponse.from(activeVisit);
    }

    public VisitResponse dischargePatient(String id, DischargeVisitRequest request) {
        PatientVisit visit = findVisitOrThrow(id);

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!assignmentRepository.existsByVisitIdAndUserIdAndStatus(visit.getId(), currentUserId, AssignmentStatus.ACTIVE)) {
            throw new ForbiddenActionException("You are not actively assigned to this admission");
        }

        if (visit.getStatus() == VisitStatus.DISCHARGED) {
            throw new ConflictException("Admission is already discharged");
        }

        Instant dischargeDate = (request != null && request.dischargeDate() != null)
                ? request.dischargeDate()
                : Instant.now();

        if (visit.getAdmissionDate() != null && dischargeDate.isBefore(visit.getAdmissionDate())) {
            throw new IllegalArgumentException("Discharge date cannot be before admission date");
        }

        visit.setStatus(VisitStatus.DISCHARGED);
        visit.setDischargeDate(dischargeDate);
        visit.setDischargedBy(currentUserId);

        return VisitResponse.from(visitRepository.save(visit));
    }

    private PatientVisit findVisitOrThrow(String id) {
        return visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Admission not found"));
    }

    private void enforceVisitReadAccess(String visitId) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        if (!assignmentRepository.existsByVisitIdAndUserId(visitId, currentUserId)) {
            throw new ForbiddenActionException("You are not assigned to this admission");
        }
    }

    private String generateUniqueVisitId() {
        String candidate;
        do {
            candidate = "VIS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (visitRepository.existsByVisitId(candidate));
        return candidate;
    }
}
