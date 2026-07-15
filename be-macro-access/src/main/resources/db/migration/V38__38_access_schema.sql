-- V38: Authorization schema - capabilities, roles, assignments

-- Capability catalog
CREATE TABLE IF NOT EXISTS capabilities (
    id UUID PRIMARY KEY,
    key VARCHAR(255) NOT NULL UNIQUE,
    resource_type VARCHAR(100) NOT NULL,
    action VARCHAR(100) NOT NULL,
    description VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);

-- Roles
CREATE TABLE IF NOT EXISTS roles (
    id UUID PRIMARY KEY,
    org_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    system_role BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(org_id, name)
);

-- Role-Capability mapping
CREATE TABLE IF NOT EXISTS role_capabilities (
    id UUID PRIMARY KEY,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    capability_id UUID NOT NULL REFERENCES capabilities(id) ON DELETE CASCADE,
    UNIQUE(role_id, capability_id)
);

-- Role assignments
CREATE TABLE IF NOT EXISTS role_assignments (
    id UUID PRIMARY KEY,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    principal_type VARCHAR(50) NOT NULL,
    principal_id UUID NOT NULL,
    scope_type VARCHAR(50) NOT NULL,
    scope_id UUID,
    granted_by UUID,
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(role_id, principal_type, principal_id, scope_type, scope_id)
);

CREATE INDEX IF NOT EXISTS idx_roles_org ON roles(org_id);
CREATE INDEX IF NOT EXISTS idx_role_assignments_principal ON role_assignments(principal_type, principal_id);
CREATE INDEX IF NOT EXISTS idx_role_assignments_scope ON role_assignments(scope_type, scope_id);
CREATE INDEX IF NOT EXISTS idx_role_capabilities_role ON role_capabilities(role_id);

-- Seed capabilities
INSERT INTO capabilities (id, key, resource_type, action, description) VALUES
    (gen_random_uuid(), 'organization.manage', 'organization', 'manage', 'Manage organization settings'),
    (gen_random_uuid(), 'organization.manage_members', 'organization', 'manage_members', 'Manage organization members'),
    (gen_random_uuid(), 'organization.view', 'organization', 'view', 'View organization details'),
    (gen_random_uuid(), 'team.create', 'team', 'create', 'Create teams'),
    (gen_random_uuid(), 'team.update', 'team', 'update', 'Update team details'),
    (gen_random_uuid(), 'team.delete', 'team', 'delete', 'Delete teams'),
    (gen_random_uuid(), 'team.metric.read', 'team_metric', 'read', 'Read team metrics'),
    (gen_random_uuid(), 'team.member.manage', 'team_member', 'manage', 'Manage team members'),
    (gen_random_uuid(), 'role.manage', 'role', 'manage', 'Manage roles and permissions'),
    (gen_random_uuid(), 'rule.publish', 'rule', 'publish', 'Publish authorization rules'),
    (gen_random_uuid(), 'authorization.simulate', 'authorization', 'simulate', 'Simulate authorization decisions'),
    (gen_random_uuid(), 'authorization.explain', 'authorization', 'explain', 'Explain authorization decisions'),
    (gen_random_uuid(), 'team_group.manage', 'team_group', 'manage', 'Manage team groups'),
    (gen_random_uuid(), 'organization.archive', 'organization', 'archive', 'Archive organization'),
    (gen_random_uuid(), 'team.archive', 'team', 'archive', 'Archive teams')
ON CONFLICT (key) DO NOTHING;

-- Seed system roles
INSERT INTO roles (id, org_id, name, description, system_role, status) VALUES
    (gen_random_uuid(), NULL, 'ORGANIZATION_OWNER', 'Full access to organization and all resources', TRUE, 'ACTIVE'),
    (gen_random_uuid(), NULL, 'ORGANIZATION_ADMIN', 'Administrative access to organization', TRUE, 'ACTIVE'),
    (gen_random_uuid(), NULL, 'TEAM_LEAD', 'Manage teams and view metrics in scope', TRUE, 'ACTIVE'),
    (gen_random_uuid(), NULL, 'MEMBER', 'Basic team member with metric access', TRUE, 'ACTIVE'),
    (gen_random_uuid(), NULL, 'VIEWER', 'Read-only access to visible resources', TRUE, 'ACTIVE')
ON CONFLICT (org_id, name) DO NOTHING;
