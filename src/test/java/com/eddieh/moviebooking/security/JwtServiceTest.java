package com.eddieh.moviebooking.security;


import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class JwtServiceTest {
    private static final String TEST_SECRET = "ZGV2LW9ubHktc2VjcmV0LWtlYS1jaGFuZ2UtbWUtaW4tcHJvZC0xMjM0NTY=";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(TEST_SECRET, 900_000L);
    }

    @Test
    void generateAndParseToken_success() {
        String token = jwtService.generateAccessToken("user@example.com", "USER");

        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.getEmailFromToken(token)).isEqualTo("user@example.com");

        Claims claims = jwtService.parse(token);
        assertThat(claims.get("role", String.class)).isEqualTo("USER");
    }

    @Test
    void validateToken_invalidOrMalformed_returnFalse() {
        assertThat(jwtService.validateToken("invalid.token.here")).isFalse();
    }
}
