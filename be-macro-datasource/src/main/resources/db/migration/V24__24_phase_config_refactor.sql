-- V24: Phase Configuration Refactor - Single phases list with PhaseType

-- Add phase_type and sort_order columns to phase_config
ALTER TABLE phase_config ADD COLUMN IF NOT EXISTS phase_type VARCHAR(50) NOT NULL DEFAULT 'IN_PROGRESS';
ALTER TABLE phase_config ADD COLUMN IF NOT EXISTS sort_order INTEGER;

-- Add analysis_id column (migration from two separate join columns)
ALTER TABLE phase_config ADD COLUMN IF NOT EXISTS analysis_id UUID;

-- Migrate existing data from analysis_id_reaction (backlog) and analysis_id_cycle (in_progress)
UPDATE phase_config SET phase_type = 'BACKLOG', analysis_id = analysis_id_reaction WHERE analysis_id_reaction IS NOT NULL;
UPDATE phase_config SET phase_type = 'IN_PROGRESS', analysis_id = analysis_id_cycle WHERE analysis_id_cycle IS NOT NULL;

-- Drop old join columns
ALTER TABLE phase_config DROP COLUMN IF EXISTS analysis_id_reaction;
ALTER TABLE phase_config DROP COLUMN IF EXISTS analysis_id_cycle;

-- Add foreign key constraint
ALTER TABLE phase_config ADD CONSTRAINT fk_phase_config_analysis FOREIGN KEY (analysis_id) REFERENCES specification_analysis(id) ON DELETE CASCADE;

-- Update specification_analysis table
ALTER TABLE specification_analysis ALTER COLUMN board_type TYPE VARCHAR(50);

-- Add reaction time configuration columns
ALTER TABLE specification_analysis ADD COLUMN IF NOT EXISTS reaction_time_calc_type VARCHAR(50) DEFAULT 'ISSUE_CREATION_DATE';
ALTER TABLE specification_analysis ADD COLUMN IF NOT EXISTS reaction_time_custom_state VARCHAR(255);
ALTER TABLE specification_analysis ADD COLUMN IF NOT EXISTS planning_day_grace_period INTEGER DEFAULT 1;

-- Update sort_order based on existing phase_order
UPDATE phase_config pc SET sort_order = subq.phase_order
FROM (
    SELECT id, phase_order FROM phase_config WHERE phase_order IS NOT NULL
) subq
WHERE pc.id = subq.id;

-- Comments
COMMENT ON COLUMN phase_config.phase_type IS 'Type of phase: BACKLOG, TODO, or IN_PROGRESS';
COMMENT ON COLUMN phase_config.sort_order IS 'Order of phase within its type';
COMMENT ON COLUMN specification_analysis.reaction_time_calc_type IS 'How to calculate reaction time: SPRINT_START_DATE, ISSUE_CREATION_DATE, or CUSTOM_STATE';
COMMENT ON COLUMN specification_analysis.reaction_time_custom_state IS 'Custom state for reaction time calculation if type is CUSTOM_STATE';
COMMENT ON COLUMN specification_analysis.planning_day_grace_period IS 'Days after sprint start to ignore status changes (Scrum only)';
