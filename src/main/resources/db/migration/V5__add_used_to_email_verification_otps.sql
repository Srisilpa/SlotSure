-- V5: Add used flag to email verification OTPs

ALTER TABLE email_verification_otps
ADD COLUMN used BIT(1) NOT NULL DEFAULT b'0';