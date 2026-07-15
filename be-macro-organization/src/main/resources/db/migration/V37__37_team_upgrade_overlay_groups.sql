-- V37: Team upgrade + overlay groups

-- Add new fields to teams
ALTER TABLE teams
    ADD COLUMN IF NOT EXISTS external_reference_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS archived_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS source VARCHAR(100);

CREATE INDEX IF NOT EXISTS idx_teams_external_ref ON teams(external_reference_id);
CREATE INDEX IF NOT EXISTS idx_teams_status ON teams(status);

-- Add membership_type to team_memberships
ALTER TABLE team_memberships
    ADD COLUMN IF NOT EXISTS membership_type VARCHAR(50) DEFAULT 'PRIMARY',
    ADD COLUMN IF NOT EXISTS status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE';

CREATE INDEX IF NOT EXISTS idx_memberships_type ON team_memberships(membership_type);

-- Team groups (overlay groupings)
CREATE TABLE IF NOT EXISTS team_groups (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255),
    kind VARCHAR(50) NOT NULL DEFAULT 'CUSTOM',
    description VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(org_id, slug)
);

-- Team group members (bridge table)
CREATE TABLE IF NOT EXISTS team_group_members (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL REFERENCES team_groups(id) ON DELETE CASCADE,
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(group_id, team_id)
);

CREATE INDEX IF NOT EXISTS idx_group_members_group ON team_group_members(group_id);
CREATE INDEX IF NOT EXISTS idx_group_members_team ON team_group_members(team_id);
CREATE INDEX IF NOT EXISTS idx_team_groups_org ON team_groups(org_id);
