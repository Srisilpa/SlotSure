
package com.slotsure;

import com.slotsure.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@SpringBootTest
class EmailServiceTest {

    @Autowired
    private EmailService emailService;
    @EnabledIfEnvironmentVariable(
            named = "RUN_EMAIL_TEST",
            matches = "true"
    )
    @Test
    void sendTestEmail() {

        String recipient = System.getenv("MAIL_USERNAME");

        if (recipient == null || recipient.isBlank()) {
            throw new IllegalStateException(
                    "MAIL_USERNAME environment variable is not configured"
            );
        }

        emailService.sendEmail(
                recipient,
                "SlotSure - Email Configuration Test",
                "Hello! Your SlotSure application can successfully send emails."
        );
    }
}
