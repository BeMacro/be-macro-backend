-- V43: Track when a user was last seen via an authenticated request (used for invite/active status)

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS last_login_at TIMESTAMP;
