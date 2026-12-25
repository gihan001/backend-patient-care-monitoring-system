package com.pcms.vital;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.pcms.assignment.AssignmentStatus;
import com.pcms.assignment.PatientAssignmentRepository;
import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.patient.PatientRepository;
import com.pcms.visit.PatientVisit;
import com.pcms.visit.PatientVisitRepository;
import com.pcms.visit.VisitStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class VitalSignServiceTest {

    private VitalSignRepository vitalSignRepository;
    private PatientRepository patientRepository;
    private PatientVisitRepository visitRepository;
    private PatientAssignmentRepository assignmentRepository;
    private VitalSignService vitalSignService;

    @BeforeEach
    void setUp() {
        vitalSignRepository = mock(VitalSignRepository.class);
        patientRepository = mock(PatientRepository.class);
        visitRepository = mock(PatientVisitRepository.class);
        assignmentRepository = mock(PatientAssignmentRepository.class);
        vitalSignService = new VitalSignService(
                vitalSignRepository, patientRepository, visitRepository, assignmentRepository
        );
        setAuth("nurse-1", "ROLE_NURSE");
        when(patientRepository.existsById("p-1")).thenReturn(true);
        when(visitRepository.findById("v-1")).thenReturn(Optional.of(admittedVisit("v-1", "p-1")));
        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "nurse-1", AssignmentStatus.ACTIVE))
                .thenReturn(true);
        when(vitalSignRepository.save(any(VitalSign.class))).thenAnswer(inv -> {
            VitalSign vs = inv.getArgument(0);
            vs.setId("vs-1");
            return vs;
        });
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordHeartRateAndBloodPressureSuccess() {
        VitalSignResponse hr = vitalSignService.recordVitalSign(new RecordVitalSignRequest(
                "p-1", "v-1", VitalSignType.HEART_RATE, 76.0, null, null, Instant.now().minusSeconds(60)
        ));
        assertEquals("bpm", hr.unit());
        assertEquals(76.0, hr.value());
        assertEquals("nurse-1", hr.recordedBy());

        VitalSignResponse bp = vitalSignService.recordVitalSign(new RecordVitalSignRequest(
                "p-1", "v-1", VitalSignType.BLOOD_PRESSURE, null, 120, 80, Instant.now().minusSeconds(60)
        ));
        assertEquals("mmHg", bp.unit());
        assertEquals(120, bp.systolic());
        assertEquals(80, bp.diastolic());
    }

    @Test
    void rejectInvalidBloodPressureAndOutOfRangeValues() {
        assertThrows(IllegalArgumentException.class, () -> vitalSignService.recordVitalSign(
                new RecordVitalSignRequest("p-1", "v-1", VitalSignType.BLOOD_PRESSURE, null, 80, 120, null)
        ));
        assertThrows(IllegalArgumentException.class, () -> vitalSignService.recordVitalSign(
                new RecordVitalSignRequest("p-1", "v-1", VitalSignType.TEMPERATURE, 55.0, null, null, null)
        ));
        assertThrows(IllegalArgumentException.class, () -> vitalSignService.recordVitalSign(
                new RecordVitalSignRequest("p-1", "v-1", VitalSignType.OXYGEN_SATURATION, 105.0, null, null, null)
        ));
    }

    @Test
    void rejectVitalSignForDischargedAdmission() {
        PatientVisit discharged = admittedVisit("v-1", "p-1");
        discharged.setStatus(VisitStatus.DISCHARGED);
        when(visitRepository.findById("v-1")).thenReturn(Optional.of(discharged));

        assertThrows(ConflictException.class, () -> vitalSignService.recordVitalSign(
                new RecordVitalSignRequest("p-1", "v-1", VitalSignType.HEART_RATE, 72.0, null, null, null)
        ));
    }

    @Test
    void rejectVitalSignByUnassignedUser() {
        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "nurse-1", AssignmentStatus.ACTIVE))
                .thenReturn(false);

        assertThrows(ForbiddenActionException.class, () -> vitalSignService.recordVitalSign(
                new RecordVitalSignRequest("p-1", "v-1", VitalSignType.HEART_RATE, 72.0, null, null, null)
        ));
    }

    @Test
    void retrieveHistoryAndLatestVitals() {
        when(assignmentRepository.existsByPatientIdAndUserId("p-1", "nurse-1")).thenReturn(true);

        VitalSign hr = new VitalSign();
        hr.setId("vs-hr");
        hr.setPatientId("p-1");
        hr.setType(VitalSignType.HEART_RATE);
        hr.setValue(78.0);
        hr.setUnit("bpm");
        hr.setMeasuredAt(Instant.now().minusSeconds(120));

        Instant from = Instant.now().minusSeconds(3600);
        Instant to = Instant.now();
        when(vitalSignRepository.findByPatientIdAndMeasuredAtBetweenOrderByMeasuredAtDesc("p-1", from, to))
                .thenReturn(List.of(hr));
        when(vitalSignRepository.findFirstByPatientIdAndTypeAndStatusOrderByMeasuredAtDesc(
                "p-1", VitalSignType.HEART_RATE, VitalSignStatus.VALID
        )).thenReturn(Optional.of(hr));

        List<VitalSignResponse> history = vitalSignService.getPatientVitalHistory("p-1", null, from, to);
        assertEquals(1, history.size());

        List<VitalSignResponse> latest = vitalSignService.getLatestVitalSigns("p-1");
        assertEquals(1, latest.size());
        assertEquals(VitalSignType.HEART_RATE, latest.get(0).type());
    }

    private PatientVisit admittedVisit(String id, String patientId) {
        PatientVisit v = new PatientVisit();
        v.setId(id);
        v.setPatientId(patientId);
        v.setStatus(VisitStatus.ADMITTED);
        return v;
    }

    private void setAuth(String userId, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
                userId, null, List.of(new SimpleGrantedAuthority(role))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
