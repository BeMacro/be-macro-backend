-- V39: Composite rule engine - policy sets and rules

-- Authorization policy sets
CREATE TABLE IF NOT EXISTS authorization_policy_sets (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    combining_algorithm VARCHAR(50) NOT NULL DEFAULT 'DENY_OVERRIDES',
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(org_id, name)
);

-- Authorization rules
CREATE TABLE IF NOT EXISTS authorization_rules (
    id UUID PRIMARY KEY,
    policy_set_id UUID NOT NULL REFERENCES authorization_policy_sets(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    capability_id UUID NOT NULL REFERENCES capabilities(id),
    effect VARCHAR(50) NOT NULL,
    priority INTEGER NOT NULL DEFAULT 0,
    condition_tree JSONB,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    version INTEGER NOT NULL DEFAULT 1,
    created_by UUID,
    published_by UUID,
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version_number BIGINT
);

CREATE INDEX IF NOT EXISTS idx_policy_sets_org ON authorization_policy_sets(org_id);
CREATE INDEX IF NOT EXISTS idx_rules_policy_set ON authorization_rules(policy_set_id);
CREATE INDEX IF NOT EXISTS idx_rules_status ON authorization_rules(status);
CREATE INDEX IF NOT EXISTS idx_rules_capability ON authorization_rules(capability_id);
