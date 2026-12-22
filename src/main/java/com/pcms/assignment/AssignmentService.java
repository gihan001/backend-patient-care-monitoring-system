package com.pcms.assignment;

import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.common.ResourceNotFoundException;
import com.pcms.patient.PatientRepository;
import com.pcms.security.SecurityUtils;
import com.pcms.user.Role;
import com.pcms.user.User;
import com.pcms.user.UserRepository;
import com.pcms.user.UserStatus;
import com.pcms.visit.PatientVisit;
import com.pcms.visit.PatientVisitRepository;
import com.pcms.visit.VisitStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AssignmentService {

    private final PatientAssignmentRepository assignmentRepository;
    private final PatientVisitRepository visitRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;

    public AssignmentService(
            PatientAssignmentRepository assignmentRepository,
            PatientVisitRepository visitRepository,
            PatientRepository patientRepository,
            UserRepository userRepository
    ) {
        this.assignmentRepository = assignmentRepository;
        this.visitRepository = visitRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
    }

    public AssignmentResponse createAssignment(CreateAssignmentRequest request) {
        String currentDoctorId = SecurityUtils.getCurrentUserId();
        String patientId = request.patientId().trim();
        String visitId = request.visitId().trim();
        String targetUserId = request.userId().trim();

        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found");
        }

        PatientVisit visit = visitRepository.findById(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Admission not found"));

        if (!visit.getPatientId().equals(patientId)) {
            throw new IllegalArgumentException("Admission does not belong to the specified patient");
        }

        if (visit.getStatus() != VisitStatus.ADMITTED) {
            throw new ConflictException("Cannot assign staff to a discharged admission");
        }

        boolean callerAssigned = assignmentRepository.existsByVisitIdAndUserIdAndStatus(
                visitId, currentDoctorId, AssignmentStatus.ACTIVE
        );
        if (!callerAssigned) {
            throw new ForbiddenActionException("You must be actively assigned to this admission to assign staff");
        }

        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Assigned user not found"));

        if (targetUser.getStatus() != UserStatus.ACTIVE) {
            throw new ConflictException("Cannot assign an inactive user");
        }

        if (targetUser.getRole() != Role.DOCTOR && targetUser.getRole() != Role.NURSE) {
            throw new IllegalArgumentException("Only DOCTOR or NURSE users can be assigned to an admission");
        }

        if (assignmentRepository.existsByVisitIdAndUserIdAndStatus(visitId, targetUserId, AssignmentStatus.ACTIVE)) {
            throw new ConflictException("User is already actively assigned to this admission");
        }

        PatientAssignment assignment = new PatientAssignment();
        assignment.setPatientId(patientId);
        assignment.setVisitId(visitId);
        assignment.setUserId(targetUserId);
        assignment.setAssignedBy(currentDoctorId);
        assignment.setAssignedAt(Instant.now());
        assignment.setStatus(AssignmentStatus.ACTIVE);

        return AssignmentResponse.from(assignmentRepository.save(assignment));
    }

    public List<AssignmentResponse> getAssignments(
            String patientId,
            String visitId,
            String userId,
            AssignmentStatus status
    ) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        List<PatientAssignment> results;

        if (visitId != null && !visitId.isBlank()) {
            String trimmedVisitId = visitId.trim();
            if (!assignmentRepository.existsByVisitIdAndUserId(trimmedVisitId, currentUserId)) {
                throw new ForbiddenActionException("You do not have access to assignments for this admission");
            }
            results = assignmentRepository.findByVisitId(trimmedVisitId);
        } else if (patientId != null && !patientId.isBlank()) {
            String trimmedPatientId = patientId.trim();
            if (!assignmentRepository.existsByPatientIdAndUserId(trimmedPatientId, currentUserId)) {
                throw new ForbiddenActionException("You do not have access to assignments for this patient");
            }
            results = assignmentRepository.findByPatientId(trimmedPatientId);
        } else {
            if (userId != null && !userId.isBlank() && !userId.trim().equals(currentUserId)) {
                throw new ForbiddenActionException("You can only view your own assignments without specifying an assigned patient or admission");
            }
            results = assignmentRepository.findByUserId(currentUserId);
        }

        return results.stream()
                .filter(a -> userId == null || userId.isBlank() || a.getUserId().equals(userId.trim()))
                .filter(a -> status == null || a.getStatus() == status)
                .map(AssignmentResponse::from)
                .toList();
    }

    public AssignmentResponse deactivateAssignment(String id) {
        String currentDoctorId = SecurityUtils.getCurrentUserId();

        PatientAssignment assignment = assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));

        boolean callerAssigned = assignmentRepository.existsByVisitIdAndUserIdAndStatus(
                assignment.getVisitId(), currentDoctorId, AssignmentStatus.ACTIVE
        );
        if (!callerAssigned) {
            throw new ForbiddenActionException("You must be actively assigned to this admission to deactivate assignments");
        }

        if (assignment.getStatus() == AssignmentStatus.INACTIVE) {
            throw new ConflictException("Assignment is already inactive");
        }

        assignment.setStatus(AssignmentStatus.INACTIVE);
        assignment.setDeactivatedAt(Instant.now());

        return AssignmentResponse.from(assignmentRepository.save(assignment));
    }
}
