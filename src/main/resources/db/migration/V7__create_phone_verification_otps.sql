
-- V7: Create phone verification OTP table

CREATE TABLE phone_verification_otps (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    used BIT(1) NOT NULL DEFAULT b'0',
    last_sent_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,

    PRIMARY KEY (id),

    UNIQUE KEY uk_phone_verification_user (user_id),

    CONSTRAINT fk_phone_verification_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;
