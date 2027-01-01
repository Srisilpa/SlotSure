-- V8: Add deleted_at column to users
ALTER TABLE users
ADD COLUMN deleted_at DATETIME(6) NULL;

CREATE INDEX idx_users_deleted_at
ON users(deleted_at);