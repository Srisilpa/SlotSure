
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

import com.slotsure.dto.EmailVerificationResponse;
import com.slotsure.entity.EmailVerificationOtp;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.repository.EmailVerificationOtpRepository;
import com.slotsure.repository.UserRepository;

@Service
public class EmailVerificationService {

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    private static final String INVALID_OTP_MESSAGE =
            "Invalid or expired verification code";

    private final EmailVerificationOtpRepository otpRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    public EmailVerificationService(
            EmailVerificationOtpRepository otpRepository,
            UserRepository userRepository,
            EmailService emailService) {

        this.otpRepository = otpRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void sendVerificationOtp(User user) {

        String otp = generateOtp();
        LocalDateTime now = LocalDateTime.now();

        EmailVerificationOtp verificationOtp = otpRepository
                .findByUser_Id(user.getId())
                .orElseGet(EmailVerificationOtp::new);

        verificationOtp.setUser(user);
        verificationOtp.setOtpHash(hashOtp(otp));
        verificationOtp.setExpiresAt(now.plusMinutes(OTP_EXPIRY_MINUTES));
        verificationOtp.setAttempts(0);
        verificationOtp.setLastSentAt(now);
        if (verificationOtp.getId() == null) {
            verificationOtp.setCreatedAt(now);
        }
        verificationOtp.setUsed(false);
        otpRepository.save(verificationOtp);

        sendOtpEmail(user, otp);
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public EmailVerificationResponse verifyEmail(String email, String otp) {

        User user = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new BadRequestException(INVALID_OTP_MESSAGE));

        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }

        EmailVerificationOtp verificationOtp = otpRepository
                .findByUserIdForUpdate(user.getId())
                .orElseThrow(() -> new BadRequestException(INVALID_OTP_MESSAGE));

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

        user.setEmailVerified(true);
        verificationOtp.setUsed(true);

        userRepository.save(user);
        otpRepository.save(verificationOtp);

        return new EmailVerificationResponse(
                "Email verified successfully"
        );
    }

    @Transactional
    public EmailVerificationResponse resendEmailOtp(String email) {

        User user = userRepository.findByEmail(normalizeEmail(email))
                .orElse(null);

        if (user == null || user.isEmailVerified()) {
            return new EmailVerificationResponse(
                    "If an unverified account exists, a verification OTP will be sent."
            );
        }

        EmailVerificationOtp verificationOtp = otpRepository
                .findByUserIdForUpdate(user.getId())
                .orElseThrow(() -> new BadRequestException(
                        "Verification request not found. Please register again."
                ));

        LocalDateTime now = LocalDateTime.now();

        long secondsSinceLastSent = Duration.between(
                verificationOtp.getLastSentAt(),
                now
        ).getSeconds();

        if (secondsSinceLastSent < RESEND_COOLDOWN_SECONDS) {
            throw new BadRequestException(
                    "Please wait before requesting another OTP"
            );
        }

        String otp = generateOtp();

        verificationOtp.setOtpHash(hashOtp(otp));
        verificationOtp.setExpiresAt(now.plusMinutes(OTP_EXPIRY_MINUTES));
        verificationOtp.setAttempts(0);
        verificationOtp.setLastSentAt(now);
        verificationOtp.setUsed(false);

        otpRepository.save(verificationOtp);

        sendOtpEmail(user, otp);

        return new EmailVerificationResponse(
                "If an unverified account exists, a verification OTP will be sent."
        );
    }

    private String generateOtp() {
        return String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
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

    private void sendOtpEmail(User user, String otp) {

        String subject = "SlotSure - Verify Your Email";

        String body = "Hello " + user.getFullName() + ",\n\n"
                + "Your SlotSure email verification OTP is: " + otp + "\n\n"
                + "This OTP expires in 5 minutes.\n"
                + "Please do not share this OTP with anyone.\n\n"
                + "Regards,\nSlotSure Team";

        emailService.sendEmail(user.getEmail(), subject, body);
    }
}
