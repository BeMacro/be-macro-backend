-- V44: Audit trail for critical write operations (role/assignment/team/organization/user)

CREATE TABLE IF NOT EXISTS audit_log (
    id                  UUID PRIMARY KEY,
    actor_id            UUID NOT NULL,
    actor_email         VARCHAR(255) NOT NULL,
    actor_display_name  VARCHAR(255),
    action              VARCHAR(100) NOT NULL,
    target_type         VARCHAR(100) NOT NULL,
    target_id           UUID,
    reason              VARCHAR(1000),
    outcome             VARCHAR(20) NOT NULL,
    error_message       VARCHAR(2000),
    organization_id     UUID,
    created_at          TIMESTAMP NOT NULL,
    last_modified_at    TIMESTAMP NOT NULL,
    version             BIGINT
);

CREATE INDEX IF NOT EXISTS idx_audit_log_org_created ON audit_log (organization_id, created_at);
CREATE INDEX IF NOT EXISTS idx_audit_log_actor ON audit_log (actor_id);
CREATE INDEX IF NOT EXISTS idx_audit_log_target ON audit_log (target_type, target_id);
