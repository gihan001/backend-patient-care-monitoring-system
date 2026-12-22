package com.pcms.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.pcms.assignment.AssignmentStatus;
import com.pcms.assignment.PatientAssignmentRepository;
import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.visit.PatientVisitRepository;
import com.pcms.visit.VisitStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class PatientServiceTest {

    private PatientRepository patientRepository;
    private PatientVisitRepository visitRepository;
    private PatientAssignmentRepository assignmentRepository;
    private PatientService patientService;

    @BeforeEach
    void setUp() {
        patientRepository = mock(PatientRepository.class);
        visitRepository = mock(PatientVisitRepository.class);
        assignmentRepository = mock(PatientAssignmentRepository.class);
        patientService = new PatientService(patientRepository, visitRepository, assignmentRepository);
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createPatientGeneratesUniquePatientId() {
        setAuth("doc-1", "ROLE_DOCTOR");
        when(patientRepository.existsByPatientId(any())).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId("p-1");
            return p;
        });

        PatientResponse created = patientService.createPatient(new CreatePatientRequest(
                "Kamal Perera", LocalDate.of(1990, 5, 10), Gender.MALE,
                "+94771234567", "12 Main St, Colombo", "Nimal +94770001111"
        ));

        assertEquals("p-1", created.id());
        assertTrue(created.patientId().startsWith("PAT-"));
        assertEquals(PatientStatus.ACTIVE, created.status());
    }

    @Test
    void nurseCannotViewUnassignedPatient() {
        setAuth("nurse-1", "ROLE_NURSE");
        Patient p = samplePatient("p-1", "PAT-12345678");
        when(patientRepository.findById("p-1")).thenReturn(Optional.of(p));
        when(assignmentRepository.existsByPatientIdAndUserIdAndStatus("p-1", "nurse-1", AssignmentStatus.ACTIVE))
                .thenReturn(false);

        assertThrows(ForbiddenActionException.class, () -> patientService.getPatientById("p-1"));
    }

    @Test
    void doctorCanUpdatePatientAndCannotDeactivateWhileAdmitted() {
        setAuth("doc-1", "ROLE_DOCTOR");
        Patient p = samplePatient("p-1", "PAT-12345678");
        when(patientRepository.findById("p-1")).thenReturn(Optional.of(p));
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> inv.getArgument(0));

        PatientResponse updated = patientService.updatePatient("p-1", new UpdatePatientRequest(
                "Kamal Updated", LocalDate.of(1990, 5, 10), Gender.MALE,
                "+94779998888", "New Address", "Emergency +94771112222"
        ));
        assertEquals("Kamal Updated", updated.fullName());

        when(visitRepository.existsByPatientIdAndStatus("p-1", VisitStatus.ADMITTED)).thenReturn(true);
        assertThrows(ConflictException.class, () -> patientService.deactivatePatient("p-1"));

        when(visitRepository.existsByPatientIdAndStatus("p-1", VisitStatus.ADMITTED)).thenReturn(false);
        PatientResponse deactivated = patientService.deactivatePatient("p-1");
        assertEquals(PatientStatus.INACTIVE, deactivated.status());
    }

    private Patient samplePatient(String id, String patientId) {
        Patient p = new Patient();
        p.setId(id);
        p.setPatientId(patientId);
        p.setFullName("Kamal Perera");
        p.setDateOfBirth(LocalDate.of(1990, 5, 10));
        p.setGender(Gender.MALE);
        p.setContactNumber("+94771234567");
        p.setAddress("Colombo");
        p.setEmergencyContact("Nimal");
        p.setStatus(PatientStatus.ACTIVE);
        return p;
    }

    private void setAuth(String userId, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                userId, null, List.of(new SimpleGrantedAuthority(role))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
