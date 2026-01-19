-- Create datasource_deletion_audit table for audit logging
CREATE TABLE IF NOT EXISTS datasource_deletion_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    deleted_datasource_id UUID NOT NULL,
    deleted_datasource_name VARCHAR(255) NOT NULL,
    scm_type VARCHAR(50),
    deleted_by VARCHAR(100),
    deleted_by_user_id UUID,
    deletion_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT DEFAULT 0
);

-- Create indexes for audit queries
CREATE INDEX IF NOT EXISTS idx_audit_deleted_datasource_id ON datasource_deletion_audit(deleted_datasource_id);
CREATE INDEX IF NOT EXISTS idx_audit_deleted_at ON datasource_deletion_audit(created_at);
