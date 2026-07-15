-- V35: Keycloak integration - add auth fields to users, create external_identities

-- Add Keycloak fields to users
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS keycloak_subject VARCHAR(255) UNIQUE,
    ADD COLUMN IF NOT EXISTS provisioning_status VARCHAR(50),
    ADD COLUMN IF NOT EXISTS source VARCHAR(100);

CREATE INDEX IF NOT EXISTS idx_users_keycloak_subject ON users(keycloak_subject);

-- External identities table (for SCIM-ready future sync)
CREATE TABLE IF NOT EXISTS external_identities (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider_type VARCHAR(50) NOT NULL,
    external_subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(provider_type, external_subject)
);

CREATE INDEX IF NOT EXISTS idx_external_identities_user ON external_identities(user_id);
CREATE INDEX IF NOT EXISTS idx_external_identities_provider ON external_identities(provider_type, external_subject);
