package com.pcms;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pcms.assignment.AssignmentStatus;
import com.pcms.assignment.PatientAssignmentRepository;
import com.pcms.patient.PatientRepository;
import com.pcms.security.JwtService;
import com.pcms.user.Role;
import com.pcms.user.User;
import com.pcms.user.UserRepository;
import com.pcms.user.UserStatus;
import com.pcms.visit.PatientVisit;
import com.pcms.visit.PatientVisitRepository;
import com.pcms.visit.VisitStatus;
import com.pcms.vital.VitalSign;
import com.pcms.vital.VitalSignRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiSecurityAndErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private PatientRepository patientRepository;

    @MockitoBean
    private PatientVisitRepository visitRepository;

    @MockitoBean
    private PatientAssignmentRepository assignmentRepository;

    @MockitoBean
    private VitalSignRepository vitalSignRepository;

    private String adminToken;
    private String doctorToken;
    private String nurseToken;

    @BeforeEach
    void setUp() {
        User admin = user("admin-1", "admin", "admin@pcms.local", Role.ADMIN, UserStatus.ACTIVE);
        User doctor = user("doc-1", "dr.one", "doc@pcms.local", Role.DOCTOR, UserStatus.ACTIVE);
        User nurse = user("nurse-1", "nurse.one", "nurse@pcms.local", Role.NURSE, UserStatus.ACTIVE);

        when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));
        when(userRepository.findById("doc-1")).thenReturn(Optional.of(doctor));
        when(userRepository.findById("nurse-1")).thenReturn(Optional.of(nurse));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));

        adminToken = jwtService.generateToken(admin);
        doctorToken = jwtService.generateToken(doctor);
        nurseToken = jwtService.generateToken(nurse);
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginReturns401ForInvalidPasswordAnd200WithoutPasswordHash() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usernameOrEmail\":\"admin\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usernameOrEmail\":\"admin\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(content().string(not(containsString("passwordHash"))));
    }

    @Test
    void adminCannotAccessClinicalEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/patients")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/vitals/patient/p-1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void doctorAndNurseCannotManageUsers() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void nurseCannotAdmitOrAssign() throws Exception {
        mockMvc.perform(post("/api/v1/visits")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"p-1\",\"admissionReason\":\"Fever\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/assignments")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"p-1\",\"visitId\":\"v-1\",\"userId\":\"nurse-1\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void validationErrorsReturn400WithFieldMessages() throws Exception {
        mockMvc.perform(post("/api/v1/patients")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"gender\":\"MALE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.fullName").exists())
                .andExpect(jsonPath("$.validationErrors.dateOfBirth").exists());
    }

    @Test
    void assignedNurseCanRecordVitalSignReturns201() throws Exception {
        PatientVisit visit = new PatientVisit();
        visit.setId("v-1");
        visit.setPatientId("p-1");
        visit.setStatus(VisitStatus.ADMITTED);

        when(patientRepository.existsById("p-1")).thenReturn(true);
        when(visitRepository.findById("v-1")).thenReturn(Optional.of(visit));
        when(assignmentRepository.existsByVisitIdAndUserIdAndStatus("v-1", "nurse-1", AssignmentStatus.ACTIVE))
                .thenReturn(true);
        when(vitalSignRepository.save(any(VitalSign.class))).thenAnswer(inv -> {
            VitalSign vs = inv.getArgument(0);
            vs.setId("vs-100");
            return vs;
        });

        mockMvc.perform(post("/api/v1/vitals")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "patientId": "p-1",
                                  "visitId": "v-1",
                                  "type": "BLOOD_PRESSURE",
                                  "systolic": 118,
                                  "diastolic": 76
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value("vs-100"))
                .andExpect(jsonPath("$.data.unit").value("mmHg"))
                .andExpect(jsonPath("$.data.systolic").value(118))
                .andExpect(jsonPath("$.data.diastolic").value(76));
    }

    private User user(String id, String username, String email, Role role, UserStatus status) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password123!"));
        u.setFullName(username);
        u.setRole(role);
        u.setStatus(status);
        return u;
    }
}
