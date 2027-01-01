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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_normalizesEmailAndSavesUser() {
        RegisterRequest req = new RegisterRequest("  User@Example.COM ", "Password123!", "  Nguyen Van A  ");
        when(userRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("hashed");

        authService.register(req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("user@example.com");
        assertThat(saved.getFullName()).isEqualTo("Nguyen Van A");
        assertThat(saved.getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
    }

    @Test
    void register_duplicateEmail_throwsConflictException() {
        when(userRepository.existsByEmail("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("User@Example.com", "Password123!", "Test")))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_concurrentInsertViolation_throwsConflictException() {
        when(userRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(userRepository.save(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("user@example.com", "Password123!", "Test")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void login_success_returnsTokens() {
        User user = User.builder()
                .id(1L).email("user@example.com").passwordHash("hashed").role(Role.USER).build();
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123!", "hashed")).thenReturn(true);
        when(jwtService.generateAccessToken("user@example.com", "USER")).thenReturn("access-jwt");
        when(refreshTokenService.generateRefreshToken("user@example.com")).thenReturn("refresh-uuid");

        AuthResponse res = authService.login(new LoginRequest(" USER@Example.com ", "Password123!"));

        assertThat(res.accessToken()).isEqualTo("access-jwt");
        assertThat(res.refreshToken()).isEqualTo("refresh-uuid");
    }

    @Test
    void login_wrongPassword_throwBadCredentials() {
        User user = User.builder()
                .id(1L).email("user@example.com").passwordHash("hashed").role(Role.USER).build();
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_invalidToken_throwBadCredentials() {
        when(refreshTokenService.consumeRefreshToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("bad-token")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
