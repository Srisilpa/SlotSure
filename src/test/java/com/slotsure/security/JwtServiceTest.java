package com.slotsure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET = "slotsure-unit-test-secret-key-at-least-32-bytes";

    @Test
    void generateAndValidateToken_includesExpectedClaims() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);

        User user = new User();
        user.setId(42L);
        user.setEmail("doctor@example.com");
        user.setRole(Role.DOCTOR);

        String token = jwtService.generateToken(user);

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtService.extractEmail(token)).isEqualTo("doctor@example.com");
        assertThat(jwtService.extractRole(token)).isEqualTo("DOCTOR");

        Claims claims = jwtService.parseClaims(token);
        assertThat(claims.get("email", String.class)).isEqualTo("doctor@example.com");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

    @Test
    void isTokenValid_returnsFalseForTamperedOrMalformedToken() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);

        User user = new User();
        user.setId(1L);
        user.setEmail("patient@example.com");
        user.setRole(Role.PATIENT);

        String token = jwtService.generateToken(user);
        String tamperedToken = token.substring(0, token.length() - 4) + "abcd";

        assertThat(jwtService.isTokenValid(tamperedToken)).isFalse();
        assertThat(jwtService.isTokenValid("not.a.jwt")).isFalse();
    }

    @Test
    void isTokenValid_returnsFalseForDifferentSigningKey() {
        JwtService issuer = new JwtService(TEST_SECRET, 3600000L);
        JwtService otherVerifier = new JwtService("another-different-secret-key-with-32-bytes-min", 3600000L);

        User user = new User();
        user.setId(1L);
        user.setEmail("patient@example.com");
        user.setRole(Role.PATIENT);

        String token = issuer.generateToken(user);

        assertThat(otherVerifier.isTokenValid(token)).isFalse();
    }

    @Test
    void constructor_rejectsBlankOrShortSecret() {
        assertThatThrownBy(() -> new JwtService("", 3600000L))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("too-short", 3600000L))
                .isInstanceOf(IllegalStateException.class);
    }
}
