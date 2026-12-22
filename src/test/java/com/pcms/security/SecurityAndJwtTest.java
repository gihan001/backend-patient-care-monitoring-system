package com.pcms.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.pcms.user.Role;
import com.pcms.user.User;
import com.pcms.user.UserRepository;
import com.pcms.user.UserStatus;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class SecurityAndJwtTest {

    private static final String SECRET = "test-jwt-secret-key-at-least-32-characters-long-12345";

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void generateAndValidateJwtToken() {
        JwtService jwtService = new JwtService(SECRET, 3600);
        User user = activeUser("u1", "dr.smith", Role.DOCTOR);

        String token = jwtService.generateToken(user);
        Claims claims = jwtService.parseAndValidate(token);

        assertEquals("u1", claims.getSubject());
        assertEquals("dr.smith", claims.get("username"));
        assertEquals("DOCTOR", claims.get("role"));
    }

    @Test
    void rejectTamperedAndExpiredTokens() {
        JwtService jwtService = new JwtService(SECRET, 3600);
        JwtService otherKeyService = new JwtService("another-different-secret-key-32-chars-minimum!", 3600);
        JwtService expiredService = new JwtService(SECRET, -60);

        User user = activeUser("u1", "nurse.joy", Role.NURSE);
        String validToken = jwtService.generateToken(user);
        String expiredToken = expiredService.generateToken(user);

        assertThrows(JwtException.class, () -> otherKeyService.parseAndValidate(validToken));
        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(expiredToken));
        assertThrows(JwtException.class, () -> jwtService.parseAndValidate("not.a.jwt"));
    }

    @Test
    void passwordEncoderHashesAndVerifiesWithBcrypt() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("SecretPass123!");

        assertNotEquals("SecretPass123!", hash);
        assertTrue(encoder.matches("SecretPass123!", hash));
        assertFalse(encoder.matches("WrongPassword", hash));
    }

    @Test
    void jwtFilterAuthenticatesActiveUserAndBlocksInactiveUser() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 3600);
        UserRepository userRepository = mock(UserRepository.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userRepository);

        User active = activeUser("u1", "dr.smith", Role.DOCTOR);
        String activeToken = jwtService.generateToken(active);
        when(userRepository.findById("u1")).thenReturn(Optional.of(active));

        MockHttpServletRequest req1 = new MockHttpServletRequest();
        req1.addHeader("Authorization", "Bearer " + activeToken);
        filter.doFilterInternal(req1, new MockHttpServletResponse(), new MockFilterChain());

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("u1", SecurityContextHolder.getContext().getAuthentication().getPrincipal());

        SecurityContextHolder.clearContext();

        User inactive = activeUser("u2", "old.nurse", Role.NURSE);
        inactive.setStatus(UserStatus.INACTIVE);
        String inactiveToken = jwtService.generateToken(inactive);
        when(userRepository.findById("u2")).thenReturn(Optional.of(inactive));

        MockHttpServletRequest req2 = new MockHttpServletRequest();
        req2.addHeader("Authorization", "Bearer " + inactiveToken);
        filter.doFilterInternal(req2, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private User activeUser(String id, String username, Role role) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }
}
