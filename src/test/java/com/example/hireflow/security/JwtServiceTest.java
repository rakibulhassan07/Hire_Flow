package com.example.hireflow.security;

import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-only-jwt-signing-key-at-least-32-bytes-long-for-hs256";

    private CustomUserDetails sampleUserDetails() {
        User user = User.builder()
                .id(42L)
                .email("applicant@example.com")
                .password("encoded")
                .firstName("Test")
                .lastName("User")
                .role(RoleType.APPLICANT)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();
        return new CustomUserDetails(user);
    }

    @Test
    void generateAndValidateTokenSucceedsForMatchingUser() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900_000L);
        CustomUserDetails userDetails = sampleUserDetails();

        String token = jwtService.generateToken(userDetails);

        assertNotNull(token);
        assertEquals("applicant@example.com", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, userDetails));
    }

    @Test
    void expiredTokenThrowsExpiredJwtException() {
        JwtService jwtService = new JwtService(TEST_SECRET, -1_000L);
        CustomUserDetails userDetails = sampleUserDetails();

        String expiredToken = jwtService.generateToken(userDetails);

        assertThrows(ExpiredJwtException.class, () -> jwtService.isTokenValid(expiredToken, userDetails));
    }

    @Test
    void tokenSignedWithDifferentKeyIsRejected() {
        JwtService issuer = new JwtService(TEST_SECRET, 900_000L);
        JwtService verifier = new JwtService("another-secret-key-also-at-least-32-bytes-long-for-hs256", 900_000L);

        String token = issuer.generateToken(sampleUserDetails());

        assertThrows(SignatureException.class, () -> verifier.extractUsername(token));
    }
}
