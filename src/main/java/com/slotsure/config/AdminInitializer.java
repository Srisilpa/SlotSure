package com.slotsure.config;

import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.repository.UserRepository;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Seeds the initial ADMIN account on application startup from environment variables
 * when valid credentials are configured and no admin account exists yet.
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;

    public AdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword,
            @Value("${app.admin.full-name:System Administrator}") String adminFullName) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(adminEmail) || !StringUtils.hasText(adminPassword)) {
            log.debug("Initial admin credentials are not configured; skipping admin seeding.");
            return;
        }

        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            log.warn("ADMIN_EMAIL is not a valid email format; skipping admin seeding.");
            return;
        }

        if (adminPassword.length() < MIN_PASSWORD_LENGTH) {
            log.warn("ADMIN_PASSWORD does not meet minimum length requirement ({}); skipping admin seeding.",
                    MIN_PASSWORD_LENGTH);
            return;
        }

        if (userRepository.existsByRole(Role.ADMIN)) {
            log.debug("An ADMIN account already exists; skipping admin seeding.");
            return;
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            log.warn("Configured ADMIN_EMAIL is already in use by a non-admin account; skipping admin seeding.");
            return;
        }

        User admin = new User();
        admin.setFullName(StringUtils.hasText(adminFullName) ? adminFullName.trim() : "System Administrator");
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        admin.setEmailVerified(true);

        userRepository.save(admin);
        log.info("Initial ADMIN account created for {}", normalizedEmail);
    }
}
