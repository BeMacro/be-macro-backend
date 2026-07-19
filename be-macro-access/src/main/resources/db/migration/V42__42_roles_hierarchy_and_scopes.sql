-- RoleJpaEntity maps hierarchy scope, visibility scope, condition tree and module
-- scopes that V38 never created.
ALTER TABLE roles ADD COLUMN IF NOT EXISTS hierarchy_scope_min INTEGER;
ALTER TABLE roles ADD COLUMN IF NOT EXISTS hierarchy_scope_max INTEGER;
ALTER TABLE roles ADD COLUMN IF NOT EXISTS visibility_scope VARCHAR(50) NOT NULL DEFAULT 'DESCENDANTS';
ALTER TABLE roles ADD COLUMN IF NOT EXISTS condition_tree JSONB;

CREATE TABLE IF NOT EXISTS role_module_scopes (
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    module_scope VARCHAR(50) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_role_module_scopes_role_id ON role_module_scopes(role_id);
