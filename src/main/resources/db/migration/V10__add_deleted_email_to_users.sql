ALTER TABLE users
ADD COLUMN deleted_email VARCHAR(150) NULL;

CREATE INDEX idx_users_deleted_email
ON users(deleted_email);