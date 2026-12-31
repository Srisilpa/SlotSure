
package com.slotsure.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.PhoneVerificationResponse;
import com.slotsure.entity.PhoneVerificationOtp;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.repository.PhoneVerificationOtpRepository;
import com.slotsure.repository.UserRepository;

@Service
public class PhoneVerificationService {

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    private static final String INVALID_OTP_MESSAGE =
            "Invalid or expired verification code";

    private final PhoneVerificationOtpRepository otpRepository;
    private final UserRepository userRepository;
    private final TwilioSmsService twilioSmsService;

    private final SecureRandom secureRandom = new SecureRandom();

    public PhoneVerificationService(
            PhoneVerificationOtpRepository otpRepository,
            UserRepository userRepository,
            TwilioSmsService twilioSmsService) {

        this.otpRepository = otpRepository;
        this.userRepository = userRepository;
        this.twilioSmsService = twilioSmsService;
    }

    /**
     * Sends a phone verification OTP.
     * If an OTP already exists, the resend cooldown is enforced.
     */
    @Transactional
    public PhoneVerificationResponse resendPhoneOtp(String email) {

        User user = findUser(email);

        if (!user.isEmailVerified()) {
            throw new BadRequestException(
                    "Please verify your email before verifying your phone number"
            );
        }

        if (user.isPhoneVerified()) {
            throw new BadRequestException(
                    "Phone number is already verified"
            );
        }

        if (user.getPhoneNumber() == null
                || user.getPhoneNumber().isBlank()) {
            throw new BadRequestException(
                    "No phone number is registered for this account"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        PhoneVerificationOtp verificationOtp = otpRepository
                .findByUserIdForUpdate(user.getId())
                .orElseGet(PhoneVerificationOtp::new);

        if (verificationOtp.getId() != null) {

            long secondsSinceLastSent = Duration.between(
                    verificationOtp.getLastSentAt(),
                    now
            ).getSeconds();

            if (secondsSinceLastSent < RESEND_COOLDOWN_SECONDS) {
                throw new BadRequestException(
                        "Please wait before requesting another OTP"
                );
            }
        }

        String otp = generateOtp();

        verificationOtp.setUser(user);
        verificationOtp.setOtpHash(hashOtp(otp));
        verificationOtp.setExpiresAt(
                now.plusMinutes(OTP_EXPIRY_MINUTES)
        );
        verificationOtp.setAttempts(0);
        verificationOtp.setLastSentAt(now);
        verificationOtp.setUsed(false);

        if (verificationOtp.getId() == null) {
            verificationOtp.setCreatedAt(now);
        }

        otpRepository.save(verificationOtp);

        sendOtpSms(user, otp);

        return new PhoneVerificationResponse(
                "If your account is eligible, a phone verification OTP will be sent."
        );
    }

    /**
     * Verifies the submitted phone OTP.
     */
    @Transactional(noRollbackFor = BadRequestException.class)
    public PhoneVerificationResponse verifyPhone(String email, String otp) {

        User user = findUser(email);

        if (user.isPhoneVerified()) {
            throw new BadRequestException(
                    "Phone number is already verified"
            );
        }

        PhoneVerificationOtp verificationOtp = otpRepository
                .findByUserIdForUpdate(user.getId())
                .orElseThrow(() -> new BadRequestException(
                        INVALID_OTP_MESSAGE
                ));

        LocalDateTime now = LocalDateTime.now();

        if (verificationOtp.isUsed()
                || !verificationOtp.getExpiresAt().isAfter(now)
                || verificationOtp.getAttempts() >= MAX_ATTEMPTS) {

            throw new BadRequestException(INVALID_OTP_MESSAGE);
        }

        String submittedHash = hashOtp(otp);

        if (!MessageDigest.isEqual(
                verificationOtp.getOtpHash().getBytes(StandardCharsets.UTF_8),
                submittedHash.getBytes(StandardCharsets.UTF_8))) {

            verificationOtp.setAttempts(
                    verificationOtp.getAttempts() + 1
            );

            otpRepository.save(verificationOtp);

            throw new BadRequestException(INVALID_OTP_MESSAGE);
        }

        user.setPhoneVerified(true);
        verificationOtp.setUsed(true);

        userRepository.save(user);
        otpRepository.save(verificationOtp);

        return new PhoneVerificationResponse(
                "Phone number verified successfully"
        );
    }

    private User findUser(String email) {

        String normalizedEmail = email.trim().toLowerCase();

        return userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadRequestException(
                        "User account not found"
                ));
    }

    private String generateOtp() {

        return String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );
    }

    private String hashOtp(String otp) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    otp.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "Unable to hash OTP",
                    exception
            );
        }
    }

    private void sendOtpSms(User user, String otp) {

        String message = "Your SlotSure phone verification OTP is: "
                + otp
                + ". This OTP expires in 5 minutes. "
                + "Do not share this OTP with anyone.";

        twilioSmsService.sendSms(
                user.getPhoneNumber(),
                message
        );
    }
}
