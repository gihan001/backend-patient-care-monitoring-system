package com.pcms.visit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pcms.assignment.AssignmentResponse;
import com.pcms.assignment.AssignmentService;
import com.pcms.assignment.AssignmentStatus;
import com.pcms.assignment.CreateAssignmentRequest;
import com.pcms.assignment.PatientAssignment;
import com.pcms.assignment.PatientAssignmentRepository;
import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.patient.Patient;
import com.pcms.patient.PatientRepository;
import com.pcms.patient.PatientStatus;
import com.pcms.user.Role;
import com.pcms.user.User;
import com.pcms.user.UserRepository;
import com.pcms.user.UserStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class VisitAndAssignmentServiceTest {

    private PatientVisitRepository visitRepository;
    private PatientRepository patientRepository;
    private PatientAssignmentRepository assignmentRepository;
    private UserRepository userRepository;
    private VisitService visitService;
    private AssignmentService assignmentService;

    @BeforeEach
    void setUp() {
        visitRepository = mock(PatientVisitRepository.class);
        patientRepository = mock(PatientRepository.class);
        assignmentRepository = mock(PatientAssignmentRepository.class);
        userRepository = mock(UserRepository.class);
        visitService = new VisitService(visitRepository, patientRepository, assignmentRepository);
        assignmentService = new AssignmentService(assignmentRepository, visitRepository, patientRepository, userRepository);
        setAuth("doc-1", "ROLE_DOCTOR");
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void admitPatientCreatesVisitAndAutoAssignsDoctor() {
        Patient patient = activePatient("p-1");
        when(patientRepository.findById("p-1")).thenReturn(Optional.of(patient));
        when(visitRepository.existsByPatientIdAndStatus("p-1", VisitStatus.ADMITTED)).thenReturn(false);
        when(visitRepository.existsByVisitId(any())).thenReturn(false);
        when(visitRepository.save(any(PatientVisit.class))).thenAnswer(inv -> {
            PatientVisit v = inv.getArgument(0);
            v.setId("v-1");
            return v;
        });

        VisitResponse response = visitService.admitPatient(new CreateVisitRequest("p-1", "Chest pain observation", null));

        assertEquals("v-1", response.id());
        assertTrue(response.visitId().startsWith("VIS-"));
        assertEquals(VisitStatus.ADMITTED, response.status());
        verify(assignmentRepository).save(any(PatientAssignment.class));
    }

    @Test
    void admitPatientRejectsDuplicateActiveAdmission() {
        when(patientRepository.findById("p-1")).thenReturn(Optional.of(activePatient("p-1")));
        when(visitRepository.existsByPatientIdAndStatus("p-1", VisitStatus.ADMITTED)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> visitService.admitPatient(new CreateVisitRequest("p-1", "Fever", null)));
    }

    @Test
    void dischargePatientSucceedsAndRejectsDoubleDischarge() {
        PatientVisit visit = admittedVisit("v-1", "p-1");
        when(visitRepository.findById("v-1")).thenReturn(Optional.of(visit));
        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "doc-1", AssignmentStatus.ACTIVE))
                .thenReturn(true);
        when(visitRepository.save(any(PatientVisit.class))).thenAnswer(inv -> inv.getArgument(0));

        VisitResponse discharged = visitService.dischargePatient("v-1", new DischargeVisitRequest(Instant.now()));
        assertEquals(VisitStatus.DISCHARGED, discharged.status());
        assertNotNull(discharged.dischargeDate());

        assertThrows(ConflictException.class,
                () -> visitService.dischargePatient("v-1", new DischargeVisitRequest(Instant.now())));
    }

    @Test
    void createAssignmentValidatesRoleStatusAndDuplicates() {
        when(patientRepository.existsById("p-1")).thenReturn(true);
        when(visitRepository.findById("v-1")).thenReturn(Optional.of(admittedVisit("v-1", "p-1")));
        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "doc-1", AssignmentStatus.ACTIVE))
                .thenReturn(true);

        User nurse = user("nurse-1", Role.NURSE, UserStatus.ACTIVE);
        User admin = user("admin-1", Role.ADMIN, UserStatus.ACTIVE);
        User inactiveNurse = user("nurse-2", Role.NURSE, UserStatus.INACTIVE);

        when(userRepository.findById("nurse-1")).thenReturn(Optional.of(nurse));
        when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));
        when(userRepository.findById("nurse-2")).thenReturn(Optional.of(inactiveNurse));

        assertThrows(IllegalArgumentException.class,
                () -> assignmentService.createAssignment(new CreateAssignmentRequest("p-1", "v-1", "admin-1")));
        assertThrows(ConflictException.class,
                () -> assignmentService.createAssignment(new CreateAssignmentRequest("p-1", "v-1", "nurse-2")));

        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "nurse-1", AssignmentStatus.ACTIVE))
                .thenReturn(false);
        when(assignmentRepository.save(any(PatientAssignment.class))).thenAnswer(inv -> {
            PatientAssignment a = inv.getArgument(0);
            a.setId("a-1");
            return a;
        });

        AssignmentResponse created = assignmentService.createAssignment(
                new CreateAssignmentRequest("p-1", "v-1", "nurse-1")
        );
        assertEquals("a-1", created.id());
        assertEquals(AssignmentStatus.ACTIVE, created.status());

        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "nurse-1", AssignmentStatus.ACTIVE))
                .thenReturn(true);
        assertThrows(ConflictException.class,
                () -> assignmentService.createAssignment(new CreateAssignmentRequest("p-1", "v-1", "nurse-1")));
    }

    @Test
    void unassignedDoctorCannotAssignStaff() {
        setAuth("doc-other", "ROLE_DOCTOR");
        when(patientRepository.existsById("p-1")).thenReturn(true);
        when(visitRepository.findById("v-1")).thenReturn(Optional.of(admittedVisit("v-1", "p-1")));
        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "doc-other", AssignmentStatus.ACTIVE))
                .thenReturn(false);

        assertThrows(ForbiddenActionException.class,
                () -> assignmentService.createAssignment(new CreateAssignmentRequest("p-1", "v-1", "nurse-1")));
    }

    @Test
    void deactivateAssignmentPreservesRecord() {
        PatientAssignment assignment = new PatientAssignment();
        assignment.setId("a-1");
        assignment.setVisitId("v-1");
        assignment.setPatientId("p-1");
        assignment.setUserId("nurse-1");
        assignment.setStatus(AssignmentStatus.ACTIVE);

        when(assignmentRepository.findById("a-1")).thenReturn(Optional.of(assignment));
        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "doc-1", AssignmentStatus.ACTIVE))
                .thenReturn(true);
        when(assignmentRepository.save(any(PatientAssignment.class))).thenAnswer(inv -> inv.getArgument(0));

        AssignmentResponse deactivated = assignmentService.deactivateAssignment("a-1");
        assertEquals(AssignmentStatus.INACTIVE, deactivated.status());
        assertNotNull(deactivated.deactivatedAt());
    }

    private Patient activePatient(String id) {
        Patient p = new Patient();
        p.setId(id);
        p.setStatus(PatientStatus.ACTIVE);
        return p;
    }

    private PatientVisit admittedVisit(String id, String patientId) {
        PatientVisit v = new PatientVisit();
        v.setId(id);
        v.setPatientId(patientId);
        v.setStatus(VisitStatus.ADMITTED);
        v.setAdmissionDate(Instant.now().minusSeconds(3600));
        return v;
    }

    private User user(String id, Role role, UserStatus status) {
        User u = new User();
        u.setId(id);
        u.setRole(role);
        u.setStatus(status);
        return u;
    }

    private void setAuth(String userId, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                userId, null, List.of(new SimpleGrantedAuthority(role))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
