-- Add new fields to specification_items for sprint, reporter, labels, sub-phase timing, and reaction time

ALTER TABLE specification_items ADD COLUMN IF NOT EXISTS sprint_id VARCHAR(255);
ALTER TABLE specification_items ADD COLUMN IF NOT EXISTS sprint_name VARCHAR(255);
ALTER TABLE specification_items ADD COLUMN IF NOT EXISTS reporter VARCHAR(500);
ALTER TABLE specification_items ADD COLUMN IF NOT EXISTS labels VARCHAR(2000);
ALTER TABLE specification_items ADD COLUMN IF NOT EXISTS time_in_sub_phases TEXT;
ALTER TABLE specification_items ADD COLUMN IF NOT EXISTS reaction_time_days DOUBLE PRECISION;

-- Indexes for common query patterns
CREATE INDEX IF NOT EXISTS idx_specification_items_sprint_name ON specification_items(sprint_name);
CREATE INDEX IF NOT EXISTS idx_specification_items_reporter ON specification_items(reporter);
