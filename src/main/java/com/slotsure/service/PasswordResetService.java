
package com.slotsure.service;

import com.slotsure.dto.PasswordResetResponse;
import com.slotsure.entity.PasswordResetToken;
import com.slotsure.entity.User;
import com.slotsure.repository.PasswordResetTokenRepository;
import com.slotsure.repository.UserRepository;
import com.slotsure.exception.BadRequestException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetService.class);

    private static final int TOKEN_EXPIRY_MINUTES = 15;

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final String frontendUrl;

    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(
            PasswordResetTokenRepository tokenRepository,
            UserRepository userRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder,
            @Value("${app.frontend.url}") String frontendUrl) {

        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.frontendUrl = frontendUrl;
    }

    /**
     * Generates and emails a password reset link.
     */
    @Transactional
    public PasswordResetResponse requestPasswordReset(String email) {

        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail).orElse(null);

        if (user != null) {

            tokenRepository.deleteByUserId(user.getId());

            String rawToken = generateSecureToken();
            String tokenHash = hashToken(rawToken);

            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUser(user);
            resetToken.setTokenHash(tokenHash);
            resetToken.setExpiresAt(
                    LocalDateTime.now().plusMinutes(TOKEN_EXPIRY_MINUTES));
            resetToken.setUsed(false);

            tokenRepository.save(resetToken);

            String resetLink = frontendUrl
                    + "/reset-password?token=" + rawToken;

            String subject = "SlotSure Password Reset";

            String body = "Hello " + user.getFullName() + ",\n\n"
                    + "We received a request to reset your SlotSure password.\n\n"
                    + "Use the following link to reset your password:\n"
                    + resetLink + "\n\n"
                    + "This link expires in 15 minutes and can only be used once.\n\n"
                    + "If you did not request this, please ignore this email.\n\n"
                    + "Regards,\nSlotSure Team";

            try {
                emailService.sendEmail(user.getEmail(), subject, body);
            } catch (MailException ex) {
                logger.error("Failed to send password reset email", ex);
            }
        }

        return new PasswordResetResponse(
                "If an account exists with this email, a password reset link will be sent.");
    }

    private String generateSecureToken() {

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8));

            return Base64.getEncoder().encodeToString(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
        }
    }
    /**
     * Validates the reset token and updates the user's password.
     */
    @Transactional
    public PasswordResetResponse resetPassword(String token, String newPassword) {

        String tokenHash = hashToken(token);

        PasswordResetToken resetToken = tokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset token"));

        if (resetToken.isUsed()
                || !resetToken.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Invalid or expired reset token");
        }

        User user = resetToken.getUser();

        user.setPassword(passwordEncoder.encode(newPassword));

        resetToken.setUsed(true);

        return new PasswordResetResponse("Password reset successfully");
    }
}
