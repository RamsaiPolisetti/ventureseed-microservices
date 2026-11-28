package com.ventureseed.auth.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTests {
    private final JwtUtil jwtUtil = new JwtUtil("VentureSeedTestSecretKeyThatIsLongEnoughForHs256Signing", 60_000);

    @Test
    void generatesAndReadsAValidToken() {
        String token = jwtUtil.generateToken(42L, "creator@example.com", "CREATOR");

        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.extractEmail(token)).isEqualTo("creator@example.com");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("CREATOR");
        assertThat(jwtUtil.extractUserId(token)).isEqualTo(42L);
    }

    @Test
    void rejectsAnExpiredToken() {
        JwtUtil expiredTokenIssuer = new JwtUtil(
                "VentureSeedTestSecretKeyThatIsLongEnoughForHs256Signing", -1);

        String token = expiredTokenIssuer.generateToken(42L, "creator@example.com", "CREATOR");

        assertThat(expiredTokenIssuer.validateToken(token)).isFalse();
    }
}
