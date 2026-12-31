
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

import com.slotsure.dto.PhoneVerificationResponse;
import com.slotsure.entity.PhoneVerificationOtp;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.repository.PhoneVerificationOtpRepository;
import com.slotsure.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PhoneVerificationServiceTest {

    @Mock
    private PhoneVerificationOtpRepository otpRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TwilioSmsService twilioSmsService;

    @InjectMocks
    private PhoneVerificationService phoneVerificationService;

    private User user;
    private PhoneVerificationOtp verificationOtp;

    @BeforeEach
    void setUp() {

        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
        user.setFullName("Test Patient");
        user.setPhoneNumber("+916305511923");
        user.setEmailVerified(true);
        user.setPhoneVerified(false);

        verificationOtp = new PhoneVerificationOtp();
        verificationOtp.setId(1L);
        verificationOtp.setUser(user);
        verificationOtp.setOtpHash("invalid-hash");
        verificationOtp.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        verificationOtp.setAttempts(0);
        verificationOtp.setUsed(false);
        verificationOtp.setLastSentAt(
                LocalDateTime.now().minusSeconds(90)
        );
        verificationOtp.setCreatedAt(LocalDateTime.now());
    }

    @Test
    void resendPhoneOtp_withoutExistingOtp_sendsNewOtp() {

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.empty());

        PhoneVerificationResponse response =
                phoneVerificationService.resendPhoneOtp(
                        "test@example.com"
                );

        assertThat(response.getMessage())
                .contains("phone verification OTP will be sent");

        ArgumentCaptor<PhoneVerificationOtp> otpCaptor =
                ArgumentCaptor.forClass(PhoneVerificationOtp.class);

        verify(otpRepository).save(otpCaptor.capture());

        PhoneVerificationOtp savedOtp = otpCaptor.getValue();

        assertThat(savedOtp.getOtpHash()).hasSize(64);
        assertThat(savedOtp.getAttempts()).isZero();
        assertThat(savedOtp.isUsed()).isFalse();
        assertThat(savedOtp.getExpiresAt())
                .isAfter(LocalDateTime.now());

        assertThat(savedOtp.getCreatedAt()).isNotNull();

        verify(twilioSmsService).sendSms(
                eq(user.getPhoneNumber()),
                anyString()
        );
    }

    @Test
    void verifyPhone_withCorrectOtp_verifiesPhone() {

        String otp = prepareOtpForVerification();

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        PhoneVerificationResponse response =
                phoneVerificationService.verifyPhone(
                        "test@example.com",
                        otp
                );

        assertThat(response.getMessage())
                .isEqualTo("Phone number verified successfully");

        assertThat(user.isPhoneVerified()).isTrue();
        assertThat(verificationOtp.isUsed()).isTrue();

        verify(userRepository).save(user);
        verify(otpRepository, times(2)).save(verificationOtp);
    }

    @Test
    void verifyPhone_withIncorrectOtp_incrementsAttempts() {

        verificationOtp.setOtpHash("different-hash");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                phoneVerificationService.verifyPhone(
                        "test@example.com",
                        "123456"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");

        assertThat(verificationOtp.getAttempts()).isEqualTo(1);

        verify(otpRepository).save(verificationOtp);

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyPhone_afterFiveIncorrectAttempts_rejectsOtp() {

        verificationOtp.setAttempts(5);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                phoneVerificationService.verifyPhone(
                        "test@example.com",
                        "123456"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");

        assertThat(verificationOtp.getAttempts()).isEqualTo(5);

        verify(otpRepository, never())
                .save(any(PhoneVerificationOtp.class));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyPhone_withExpiredOtp_rejectsVerification() {

        verificationOtp.setExpiresAt(
                LocalDateTime.now().minusMinutes(1)
        );

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                phoneVerificationService.verifyPhone(
                        "test@example.com",
                        "123456"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");

        assertThat(user.isPhoneVerified()).isFalse();
    }

    @Test
    void verifyPhone_withAlreadyUsedOtp_rejectsVerification() {

        verificationOtp.setUsed(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                phoneVerificationService.verifyPhone(
                        "test@example.com",
                        "123456"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Invalid or expired verification code");

        assertThat(user.isPhoneVerified()).isFalse();
    }

    @Test
    void verifyPhone_whenPhoneAlreadyVerified_rejectsRequest() {

        user.setPhoneVerified(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
                phoneVerificationService.verifyPhone(
                        "test@example.com",
                        "123456"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Phone number is already verified");

        verify(otpRepository, never())
                .findByUserIdForUpdate(any());
    }

    @Test
    void verifyPhone_withUnknownEmail_rejectsRequest() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                phoneVerificationService.verifyPhone(
                        "unknown@example.com",
                        "123456"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("User account not found");
    }

    @Test
    void resendPhoneOtp_beforeEmailVerification_rejectsRequest() {

        user.setEmailVerified(false);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
                phoneVerificationService.resendPhoneOtp(
                        "test@example.com"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(
                        "Please verify your email before verifying your phone number"
                );

        verify(twilioSmsService, never())
                .sendSms(anyString(), anyString());
    }

    @Test
    void resendPhoneOtp_withinCooldown_rejectsRequest() {

        verificationOtp.setLastSentAt(
                LocalDateTime.now().minusSeconds(30)
        );

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        assertThatThrownBy(() ->
                phoneVerificationService.resendPhoneOtp(
                        "test@example.com"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(
                        "Please wait before requesting another OTP"
                );

        verify(twilioSmsService, never())
                .sendSms(anyString(), anyString());
    }

    @Test
    void resendPhoneOtp_afterCooldown_sendsNewOtp() {

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        PhoneVerificationResponse response =
                phoneVerificationService.resendPhoneOtp(
                        "test@example.com"
                );

        assertThat(response.getMessage())
                .contains("phone verification OTP will be sent");

        assertThat(verificationOtp.getOtpHash()).hasSize(64);
        assertThat(verificationOtp.getAttempts()).isZero();
        assertThat(verificationOtp.isUsed()).isFalse();
        assertThat(verificationOtp.getExpiresAt())
                .isAfter(LocalDateTime.now());

        verify(otpRepository).save(verificationOtp);

        verify(twilioSmsService).sendSms(
                eq(user.getPhoneNumber()),
                anyString()
        );
    }

    @Test
    void resendPhoneOtp_whenPhoneAlreadyVerified_rejectsRequest() {

        user.setPhoneVerified(true);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
                phoneVerificationService.resendPhoneOtp(
                        "test@example.com"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Phone number is already verified");

        verify(twilioSmsService, never())
                .sendSms(anyString(), anyString());
    }

    @Test
    void resendPhoneOtp_withoutPhoneNumber_rejectsRequest() {

        user.setPhoneNumber(null);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() ->
                phoneVerificationService.resendPhoneOtp(
                        "test@example.com"
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(
                        "No phone number is registered for this account"
                );

        verify(twilioSmsService, never())
                .sendSms(anyString(), anyString());
    }

    private String prepareOtpForVerification() {

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.empty());

        phoneVerificationService.resendPhoneOtp(
                "test@example.com"
        );

        ArgumentCaptor<PhoneVerificationOtp> otpCaptor =
                ArgumentCaptor.forClass(PhoneVerificationOtp.class);

        verify(otpRepository).save(otpCaptor.capture());

        verificationOtp = otpCaptor.getValue();
        verificationOtp.setId(1L);

        ArgumentCaptor<String> messageCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(twilioSmsService).sendSms(
                eq(user.getPhoneNumber()),
                messageCaptor.capture()
        );

        Matcher matcher = Pattern
                .compile("(?<!\\d)\\d{6}(?!\\d)")
                .matcher(messageCaptor.getValue());

        if (!matcher.find()) {
            throw new AssertionError(
                    "OTP was not found in SMS message"
            );
        }

        when(otpRepository.findByUserIdForUpdate(1L))
                .thenReturn(Optional.of(verificationOtp));

        return matcher.group();
    }
}
