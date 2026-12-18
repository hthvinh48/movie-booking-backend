package com.eddieh.moviebooking.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private static final String KEY_PREFIX = "refresh_token:";
    private final StringRedisTemplate redisTemplate;

    @Value("${app.jwt.refresh-expiration-ms}")
    private long refreshTokenExpirationMs;

    public String generateRefreshToken(String email) {
        String token = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                KEY_PREFIX + token,
                email,
                Duration.ofMillis(refreshTokenExpirationMs)
        );
        return token;
    }

    public Optional<String> consumeRefreshToken(String token) {
        String email = redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + token);
        return Optional.ofNullable(email);
    }

    public void revokeRefreshToken(String token) {
        redisTemplate.delete(KEY_PREFIX + token);
    }
}
