-- V6: Add phone number and verification status to users

ALTER TABLE users
ADD COLUMN phone_number VARCHAR(15) NULL,
ADD COLUMN phone_verified BIT(1) NOT NULL DEFAULT b'0';

CREATE UNIQUE INDEX uk_users_phone_number
ON users (phone_number);