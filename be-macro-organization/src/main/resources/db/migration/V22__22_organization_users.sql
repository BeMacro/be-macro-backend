-- Organization Module Tables

-- Users table
CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    avatar_url VARCHAR(500),
    role VARCHAR(50) NOT NULL DEFAULT 'MEMBER',
    employment_type VARCHAR(50) NOT NULL DEFAULT 'FULL_TIME',
    vendor_name VARCHAR(255),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);

-- User identities table (identity must be globally unique)
CREATE TABLE user_identities (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    identity VARCHAR(255) NOT NULL,
    PRIMARY KEY (user_id, identity),
    UNIQUE (identity)
);

-- Organizations table
CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);

-- Organization levels table
CREATE TABLE organization_levels (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    level_index INTEGER NOT NULL,
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(org_id, level_index)
);

-- Teams table
CREATE TABLE teams (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255),
    level_id UUID NOT NULL REFERENCES organization_levels(id),
    parent_team_id UUID REFERENCES teams(id) ON DELETE SET NULL,
    depth_level INTEGER DEFAULT 0,
    is_external BOOLEAN DEFAULT FALSE,
    vendor_name VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);

-- Team ancestors closure table
CREATE TABLE team_ancestors (
    id UUID PRIMARY KEY,
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    ancestor_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    depth INTEGER NOT NULL,
    created_at TIMESTAMP,
    UNIQUE(team_id, ancestor_id)
);

-- Team memberships table
CREATE TABLE team_memberships (
    id UUID PRIMARY KEY,
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL DEFAULT 'MEMBER',
    is_primary BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(team_id, user_id)
);

-- Indexes
CREATE INDEX idx_user_identities_identity ON user_identities(identity);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);

CREATE INDEX idx_organization_levels_org ON organization_levels(org_id);

CREATE INDEX idx_teams_org ON teams(org_id);
CREATE INDEX idx_teams_parent ON teams(parent_team_id);
CREATE INDEX idx_teams_level ON teams(level_id);

CREATE INDEX idx_team_ancestors_team ON team_ancestors(team_id);
CREATE INDEX idx_team_ancestors_ancestor ON team_ancestors(ancestor_id);

CREATE INDEX idx_memberships_team ON team_memberships(team_id);
CREATE INDEX idx_memberships_user ON team_memberships(user_id);
