package com.pcms.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.pcms.common.ConflictException;
import com.pcms.common.ForbiddenActionException;
import com.pcms.security.JwtService;
import com.pcms.user.CreateUserRequest;
import com.pcms.user.Role;
import com.pcms.user.UpdateUserRequest;
import com.pcms.user.User;
import com.pcms.user.UserRepository;
import com.pcms.user.UserResponse;
import com.pcms.user.UserService;
import com.pcms.user.UserStatus;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthAndUserServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = new JwtService("test-jwt-secret-key-at-least-32-characters-long-12345", 3600);
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Test
    void loginSuccessReturnsJwtToken() {
        User user = createSampleUser("u1", "dr.perera", "dr.perera@pcms.local", "Pass1234!", Role.DOCTOR, UserStatus.ACTIVE);
        when(userRepository.findByUsername("dr.perera")).thenReturn(Optional.of(user));

        LoginResponse response = authService.login(new LoginRequest("dr.perera", "Pass1234!"));

        assertEquals("Bearer", response.tokenType());
        assertEquals("u1", response.userId());
        assertEquals(Role.DOCTOR, response.role());
    }

    @Test
    void loginFailsWithWrongPassword() {
        User user = createSampleUser("u1", "dr.perera", "dr.perera@pcms.local", "Pass1234!", Role.DOCTOR, UserStatus.ACTIVE);
        when(userRepository.findByUsername("dr.perera")).thenReturn(Optional.of(user));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("dr.perera", "WrongPass!")));
    }

    @Test
    void loginBlocksInactiveUser() {
        User user = createSampleUser("u1", "nurse.silva", "silva@pcms.local", "Pass1234!", Role.NURSE, UserStatus.INACTIVE);
        when(userRepository.findByUsername("nurse.silva")).thenReturn(Optional.of(user));

        assertThrows(ForbiddenActionException.class,
                () -> authService.login(new LoginRequest("nurse.silva", "Pass1234!")));
    }

    @Test
    void createUserHashesPasswordAndNormalizesEmail() {
        when(userRepository.existsByUsername("nurse.maya")).thenReturn(false);
        when(userRepository.existsByEmail("maya@pcms.local")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            assertNotEquals("StrongPass1!", saved.getPasswordHash());
            saved.setId("u-new");
            return saved;
        });

        UserResponse created = userService.createUser(new CreateUserRequest(
                "nurse.maya", "MAYA@PCMS.LOCAL", "StrongPass1!", "Maya Fernando", Role.NURSE
        ));

        assertEquals("u-new", created.id());
        assertEquals("maya@pcms.local", created.email());
        assertEquals(UserStatus.ACTIVE, created.status());
    }

    @Test
    void createUserRejectsDuplicateUsernameOrEmail() {
        when(userRepository.existsByUsername("admin")).thenReturn(true);
        assertThrows(ConflictException.class, () -> userService.createUser(
                new CreateUserRequest("admin", "new@pcms.local", "StrongPass1!", "Admin Two", Role.ADMIN)
        ));

        when(userRepository.existsByUsername("doctor2")).thenReturn(false);
        when(userRepository.existsByEmail("taken@pcms.local")).thenReturn(true);
        assertThrows(ConflictException.class, () -> userService.createUser(
                new CreateUserRequest("doctor2", "taken@pcms.local", "StrongPass1!", "Dr Two", Role.DOCTOR)
        ));
    }

    @Test
    void updateAndDeactivateUser() {
        User existing = createSampleUser("u1", "nurse.one", "one@pcms.local", "Pass1234!", Role.NURSE, UserStatus.ACTIVE);
        when(userRepository.findById("u1")).thenReturn(Optional.of(existing));
        when(userRepository.findByEmail("updated@pcms.local")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse updated = userService.updateUser("u1", new UpdateUserRequest(
                "updated@pcms.local", "Nurse One Updated", Role.NURSE, UserStatus.ACTIVE
        ));
        assertEquals("updated@pcms.local", updated.email());

        UserResponse deactivated = userService.deactivateUser("u1");
        assertEquals(UserStatus.INACTIVE, deactivated.status());
    }

    private User createSampleUser(String id, String username, String email, String rawPass, Role role, UserStatus status) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setFullName("Test User");
        u.setRole(role);
        u.setStatus(status);
        return u;
    }
}
