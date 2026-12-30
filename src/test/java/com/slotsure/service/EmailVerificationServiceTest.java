
package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.slotsure.dto.EmailVerificationResponse;
import com.slotsure.entity.EmailVerificationOtp;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.repository.EmailVerificationOtpRepository;
import com.slotsure.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private EmailVerificationOtpRepository otpRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private EmailVerificationService emailVerificationService;

    private User user;
    private EmailVerificationOtp verificationOtp;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
        user.setFullName("Test Patient");
        user.setEmailVerified(false);

        verificationOtp = new EmailVerificationOtp();
        verificationOtp.setId(1L);
        verificationOtp.setUser(user);
        verificationOtp.setOtpHash("invalid-hash");
        verificationOtp.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        verificationOtp.setAttempts(0);
        verificationOtp.setUsed(false);
        verificationOtp.setLastSentAt(LocalDateTime.now().minusSeconds(90));
        verificationOtp.setCreatedAt(LocalDateTime.now());
    }

    @Test
    void sendVerificationOtp_generatesAndSendsOtp() {
        when(otpRepository.findByUser_Id(1L))
                .thenReturn(Optional.empty());

        emailVerificationService.sendVerificationOtp(user);

        ArgumentCaptor<EmailVerificationOtp> otpCaptor =
                ArgumentCaptor.forClass(EmailVerificationOtp.class);

        verify(otpRepository).save(otpCaptor.capture());

        EmailVerificationOtp savedOtp = otpCaptor.getValue();

        assertThat(savedOtp.getOtpHash()).isNotBlank();
        assertThat(savedOtp.getOtpHash()).hasSize(64);
        assertThat(savedOtp.getAttempts()).isZero();
        assertThat(savedOtp.isUsed()).isFalse();
        assertThat(savedOtp.getExpiresAt())
                .isAfter(LocalDateTime.now());
        assertThat(savedOtp.getCreatedAt()).isNotNull();

        verify(emailService).sendEmail(
                eq(user.getEmail()),
                eq("SlotSure - Verify Your Email"),
                anyString()
        );
    }

    @Test
    void verifyEmail_withCorrectOtp_verifiesEmail() {
        String otp = prepareOtpForVerification();

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        EmailVerificationResponse response =
                emailVerificationService.verifyEmail(
                        "TEST@example.com", otp);

        assertThat(response.getMessage())
                .isEqualTo("Email verified successfully");

        assertThat(user.isEmailVerified()).isTrue();
        assertThat(verificationOtp.isUsed()).isTrue();

        verify(userRepository).save(user);
        verify(otpRepository).save(verificationOtp);
    }

    @Test
    void verifyEmail_withIncorrectOtp_incrementsAttempts() {
        verificationOtp.setOtpHash("different-hash");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                emailVerificationService.verifyEmail(
                        "test@example.com", "123456"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");

        assertThat(verificationOtp.getAttempts()).isEqualTo(1);
        verify(otpRepository).save(verificationOtp);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyEmail_afterFiveIncorrectAttempts_rejectsOtp() {
        verificationOtp.setAttempts(5);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                emailVerificationService.verifyEmail(
                        "test@example.com", "123456"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");

        assertThat(verificationOtp.getAttempts()).isEqualTo(5);

        verify(otpRepository, never()).save(any(EmailVerificationOtp.class));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyEmail_withExpiredOtp_rejectsVerification() {
        verificationOtp.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                emailVerificationService.verifyEmail(
                        "test@example.com", "123456"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");

        assertThat(user.isEmailVerified()).isFalse();
    }

    @Test
    void verifyEmail_withAlreadyUsedOtp_rejectsVerification() {
        verificationOtp.setUsed(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                emailVerificationService.verifyEmail(
                        "test@example.com", "123456"))
                .isInstanceOf(BadRequestException.class);

        assertThat(user.isEmailVerified()).isFalse();
    }

    @Test
    void verifyEmail_whenEmailAlreadyVerified_rejectsRequest() {
        user.setEmailVerified(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
                emailVerificationService.verifyEmail(
                        "test@example.com", "123456"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Email is already verified");

        verify(otpRepository, never())
                .findByUserIdForUpdate(any());
    }

    @Test
    void verifyEmail_withUnknownEmail_rejectsRequest() {
        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                emailVerificationService.verifyEmail(
                        "unknown@example.com", "123456"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");
    }

    @Test
    void resendEmailOtp_afterCooldown_sendsNewOtp() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        EmailVerificationResponse response =
                emailVerificationService.resendEmailOtp(
                        "test@example.com");

        assertThat(response.getMessage())
                .contains("If an unverified account exists");

        assertThat(verificationOtp.getOtpHash())
                .hasSize(64);
        assertThat(verificationOtp.getAttempts()).isZero();
        assertThat(verificationOtp.isUsed()).isFalse();
        assertThat(verificationOtp.getExpiresAt())
                .isAfter(LocalDateTime.now());

        verify(otpRepository).save(verificationOtp);
        verify(emailService).sendEmail(
                eq(user.getEmail()),
                eq("SlotSure - Verify Your Email"),
                anyString()
        );
    }

    @Test
    void resendEmailOtp_withinCooldown_rejectsRequest() {
        verificationOtp.setLastSentAt(LocalDateTime.now().minusSeconds(30));

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                emailVerificationService.resendEmailOtp(
                        "test@example.com"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Please wait before requesting another OTP");

        verify(emailService, never())
                .sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void resendEmailOtp_forUnknownEmail_returnsGenericResponse() {
        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        EmailVerificationResponse response =
                emailVerificationService.resendEmailOtp(
                        "unknown@example.com");

        assertThat(response.getMessage())
                .contains("If an unverified account exists");

        verify(emailService, never())
                .sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void resendEmailOtp_forVerifiedAccount_doesNotSendEmail() {
        user.setEmailVerified(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        emailVerificationService.resendEmailOtp(
                "test@example.com");

        verify(otpRepository, never())
                .findByUserIdForUpdate(any());

        verify(emailService, never())
                .sendEmail(anyString(), anyString(), anyString());
    }

    private String prepareOtpForVerification() {
        when(otpRepository.findByUser_Id(1L))
                .thenReturn(Optional.empty());

        emailVerificationService.sendVerificationOtp(user);

        ArgumentCaptor<String> bodyCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(emailService).sendEmail(
                eq(user.getEmail()),
                eq("SlotSure - Verify Your Email"),
                bodyCaptor.capture()
        );

        Matcher matcher = Pattern
                .compile("(?<!\\d)\\d{6}(?!\\d)")
                .matcher(bodyCaptor.getValue());

        if (!matcher.find()) {
            throw new AssertionError("OTP was not found in email body");
        }

        ArgumentCaptor<EmailVerificationOtp> otpCaptor =
                ArgumentCaptor.forClass(EmailVerificationOtp.class);

        verify(otpRepository).save(otpCaptor.capture());

        EmailVerificationOtp generatedOtp = otpCaptor.getValue();

        verificationOtp.setOtpHash(generatedOtp.getOtpHash());
        verificationOtp.setExpiresAt(generatedOtp.getExpiresAt());
        verificationOtp.setUsed(false);
        verificationOtp.setAttempts(0);

        return matcher.group();
    }
}
