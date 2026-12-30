
package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.slotsure.exception.BadRequestException;

import com.slotsure.dto.PasswordResetResponse;
import com.slotsure.entity.PasswordResetToken;
import com.slotsure.entity.User;
import com.slotsure.repository.PasswordResetTokenRepository;
import com.slotsure.repository.UserRepository;
import java.util.Optional;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    private PasswordEncoder passwordEncoder;
    private PasswordResetService passwordResetService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();

        passwordResetService = new PasswordResetService(
                tokenRepository,
                userRepository,
                emailService,
                passwordEncoder,
                "http://localhost:3000");
    }

    @Test
    void requestPasswordReset_generatesTokenAndSendsEmail() {

        User user = new User();
        user.setId(1L);
        user.setFullName("Anita Sharma");
        user.setEmail("anita@example.com");

        when(userRepository.findByEmail("anita@example.com"))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(PasswordResetToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PasswordResetResponse response =
                passwordResetService.requestPasswordReset(" Anita@Example.com ");

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);

        verify(tokenRepository).deleteByUserId(1L);
        verify(tokenRepository).save(tokenCaptor.capture());

        PasswordResetToken savedToken = tokenCaptor.getValue();

        assertThat(savedToken.getUser()).isEqualTo(user);
        assertThat(savedToken.getTokenHash()).isNotBlank();
        assertThat(savedToken.getTokenHash()).hasSize(44);
        assertThat(savedToken.isUsed()).isFalse();
        assertThat(savedToken.getExpiresAt()).isAfter(
                java.time.LocalDateTime.now());

        verify(emailService).sendEmail(
                eq("anita@example.com"),
                eq("SlotSure Password Reset"),
                contains("http://localhost:3000/reset-password?token="));

        assertThat(response.getMessage())
                .isEqualTo("If an account exists with this email, a password reset link will be sent.");
    }
    @Test
    void requestPasswordReset_unknownEmail_returnsGenericResponse() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        PasswordResetResponse response =
                passwordResetService.requestPasswordReset("unknown@example.com");

        assertThat(response.getMessage())
                .isEqualTo("If an account exists with this email, a password reset link will be sent.");

        verify(tokenRepository, never()).save(any(PasswordResetToken.class));
        verify(tokenRepository, never()).deleteByUserId(any());
        verify(emailService, never()).sendEmail(any(), any(), any());
    }
    @Test
    void resetPassword_validToken_updatesPasswordAndMarksTokenUsed() {

        String rawToken = "valid-reset-token";
        String tokenHash;

        try {
            java.security.MessageDigest digest =
                    java.security.MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            tokenHash = java.util.Base64.getEncoder().encodeToString(hash);

        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }

        User user = new User();
        user.setId(1L);
        user.setPassword("old-password");

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        resetToken.setUsed(false);

        when(tokenRepository.findByTokenHashForUpdate(tokenHash))
                .thenReturn(Optional.of(resetToken));

        PasswordResetResponse response =
                passwordResetService.resetPassword(rawToken, "NewPassword123");

        assertThat(passwordEncoder.matches("NewPassword123", user.getPassword()))
                .isTrue();

        assertThat(resetToken.isUsed()).isTrue();

        assertThat(response.getMessage())
                .isEqualTo("Password reset successfully");

        verify(tokenRepository).findByTokenHashForUpdate(tokenHash);
    }
    @Test
    void resetPassword_invalidToken_throwsBadRequestException() {

        String rawToken = "invalid-token";

        when(tokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                passwordResetService.resetPassword(rawToken, "NewPassword123"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired reset token");

        verify(tokenRepository).findByTokenHashForUpdate(anyString());
    }
    @Test
    void resetPassword_expiredToken_throwsBadRequestException() {

        String rawToken = "expired-token";
        String tokenHash;

        try {
            java.security.MessageDigest digest =
                    java.security.MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            tokenHash = java.util.Base64.getEncoder().encodeToString(hash);

        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }

        User user = new User();
        user.setId(1L);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        resetToken.setUsed(false);

        when(tokenRepository.findByTokenHashForUpdate(tokenHash))
                .thenReturn(Optional.of(resetToken));

        assertThatThrownBy(() ->
                passwordResetService.resetPassword(rawToken, "NewPassword123"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired reset token");

        assertThat(resetToken.isUsed()).isFalse();
    }
    @Test
    void resetPassword_usedToken_throwsBadRequestException() {

        String rawToken = "used-token";
        String tokenHash;

        try {
            java.security.MessageDigest digest =
                    java.security.MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            tokenHash = java.util.Base64.getEncoder().encodeToString(hash);

        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }

        User user = new User();
        user.setId(1L);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        resetToken.setUsed(true);

        when(tokenRepository.findByTokenHashForUpdate(tokenHash))
                .thenReturn(Optional.of(resetToken));

        assertThatThrownBy(() ->
                passwordResetService.resetPassword(rawToken, "NewPassword123"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired reset token");

        assertThat(resetToken.isUsed()).isTrue();
    }
    @Test
    void requestPasswordReset_emailFailure_doesNotExposeAccountInformation() {

        User user = new User();
        user.setId(1L);
        user.setFullName("Anita Sharma");
        user.setEmail("anita@example.com");

        when(userRepository.findByEmail("anita@example.com"))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(PasswordResetToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doThrow(new org.springframework.mail.MailSendException("Email failed"))
                .when(emailService)
                .sendEmail(anyString(), anyString(), anyString());

        PasswordResetResponse response =
                passwordResetService.requestPasswordReset("anita@example.com");

        assertThat(response.getMessage())
                .isEqualTo("If an account exists with this email, a password reset link will be sent.");

        verify(tokenRepository).save(any(PasswordResetToken.class));
        verify(emailService).sendEmail(anyString(), anyString(), anyString());
    }
}
