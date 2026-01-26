-- Add allow_override column to atomic_rules table
ALTER TABLE atomic_rules
    ADD COLUMN IF NOT EXISTS allow_override BOOLEAN NOT NULL DEFAULT true;

-- Add allow_override column to composite_rules table
ALTER TABLE composite_rules
    ADD COLUMN IF NOT EXISTS allow_override BOOLEAN NOT NULL DEFAULT true;

-- Add comments for documentation
COMMENT ON COLUMN atomic_rules.allow_override IS 'Flag to determine if this rule can be overridden in analysis settings';
COMMENT ON COLUMN composite_rules.allow_override IS 'Flag to determine if this rule can be overridden in analysis settings';
