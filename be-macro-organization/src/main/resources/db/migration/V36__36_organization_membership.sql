-- V36: Organization upgrade + membership

-- Add new fields to organizations
ALTER TABLE organizations
    ADD COLUMN IF NOT EXISTS slug VARCHAR(255) UNIQUE,
    ADD COLUMN IF NOT EXISTS type VARCHAR(50),
    ADD COLUMN IF NOT EXISTS status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS description VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS archived_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_organizations_slug ON organizations(slug);
CREATE INDEX IF NOT EXISTS idx_organizations_status ON organizations(status);

-- Organization memberships table
CREATE TABLE IF NOT EXISTS organization_memberships (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_code VARCHAR(100) NOT NULL,
    workforce_type VARCHAR(50),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    title VARCHAR(255),
    source VARCHAR(100),
    external_id VARCHAR(255),
    joined_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(org_id, user_id, status)
);

CREATE INDEX IF NOT EXISTS idx_org_memberships_org ON organization_memberships(org_id);
CREATE INDEX IF NOT EXISTS idx_org_memberships_user ON organization_memberships(user_id);

-- Backfill: migrate users.role + employment_type to organization_memberships
-- (Every existing user becomes a member of their first available org, or a placeholder is needed)
-- This is a safe no-op if no data exists; real backfill requires business context
-- DO NOT drop users.role and users.employment_type yet - they stay until full migration validated

-- Membership audit log (append-only)
CREATE TABLE IF NOT EXISTS membership_audit_log (
    id UUID PRIMARY KEY,
    org_id UUID,
    user_id UUID,
    event VARCHAR(100) NOT NULL,
    actor_id UUID,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    before_state JSONB,
    after_state JSONB,
    correlation_id VARCHAR(100)
);

CREATE INDEX IF NOT EXISTS idx_audit_log_org ON membership_audit_log(org_id);
CREATE INDEX IF NOT EXISTS idx_audit_log_user ON membership_audit_log(user_id);
CREATE INDEX IF NOT EXISTS idx_audit_log_occurred ON membership_audit_log(occurred_at);
