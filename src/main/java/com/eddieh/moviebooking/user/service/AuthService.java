package com.eddieh.moviebooking.user.service;

import com.eddieh.moviebooking.common.ConflictException;
import com.eddieh.moviebooking.security.JwtService;
import com.eddieh.moviebooking.security.RefreshTokenService;
import com.eddieh.moviebooking.user.dto.req.LoginRequest;
import com.eddieh.moviebooking.user.dto.req.RefreshTokenRequest;
import com.eddieh.moviebooking.user.dto.req.RegisterRequest;
import com.eddieh.moviebooking.user.dto.res.AuthResponse;
import com.eddieh.moviebooking.user.entity.Role;
import com.eddieh.moviebooking.user.entity.User;
import com.eddieh.moviebooking.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public void register(RegisterRequest req) {
        String normalizedEmail = normalizeEmail(req.email());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email đã tồn tại");
        }

        try {
            userRepository.save(User.builder()
                    .email(normalizedEmail)
                    .passwordHash(passwordEncoder.encode(req.password()))
                    .fullName(req.fullName().trim())
                    .role(Role.USER)
                    .build());
        } catch (DataIntegrityViolationException e) {
            // hai request đăng ký cùng lúc đều qua được existsByEmail, DB chặn người thứ hai
            throw new ConflictException("Email đã tồn tại");
        }
    }

    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = normalizeEmail(req.email());

        User user = userRepository.findByEmail(normalizedEmail)
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Email hoặc mật khẩu không đúng"));

        return issueTokens(user);
    }

    public AuthResponse refresh(RefreshTokenRequest req) {
        String email = refreshTokenService.consumeRefreshToken(req.refreshToken())
                .orElseThrow(() -> new BadCredentialsException("Refresh token không hợp lệ hoặc đã hết hạn"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Refresh token không hợp lệ hoặc đã hết hạn"));

        return issueTokens(user);
    }

    public void logout(RefreshTokenRequest req) {
        refreshTokenService.revokeRefreshToken(req.refreshToken());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user.getEmail(), user.getRole().name());
        String refreshToken = refreshTokenService.generateRefreshToken(user.getEmail());
        return new AuthResponse(accessToken, refreshToken);
    }
}
