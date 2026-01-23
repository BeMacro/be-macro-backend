-- ============================================================
-- V8: Update Analysis Settings Schema
-- ============================================================
-- Changes:
-- 1. Rename tables to match entity names
-- 2. Remove legacy_threshold_days (unified with churn_threshold_days)
-- 3. Add new multipliers (help_others_multiplier)
-- 4. Add PR size thresholds (small, medium)
-- 5. Add PR time targets (first_review, merge_time)
-- 6. Add PR filters (include_draft, include_closed)
-- 7. Add exclusion config fields
-- 8. Add scheduler fields (inactive_threshold, analysis_start_date)
-- ============================================================

-- Rename tables (idempotent - only if old names exist AND new names don't exist)
DO $$
BEGIN
    -- Rename coding_analyses to development_analyses only if:
    -- 1. coding_analyses exists
    -- 2. development_analyses does NOT exist
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'coding_analyses' AND table_schema = 'public')
       AND NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'development_analyses' AND table_schema = 'public') THEN
        ALTER TABLE coding_analyses RENAME TO development_analyses;
    END IF;
    
    -- Rename global_coding_analysis_settings to global_analysis_settings only if:
    -- 1. global_coding_analysis_settings exists
    -- 2. global_analysis_settings does NOT exist
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'global_coding_analysis_settings' AND table_schema = 'public')
       AND NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'global_analysis_settings' AND table_schema = 'public') THEN
        ALTER TABLE global_coding_analysis_settings RENAME TO global_analysis_settings;
    END IF;
END $$;

-- ============================================================
-- Update global_analysis_settings
-- ============================================================

-- Remove legacy_threshold_days
ALTER TABLE global_analysis_settings DROP COLUMN IF EXISTS legacy_threshold_days;

-- Add help_others_multiplier
ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS help_others_multiplier DOUBLE PRECISION NOT NULL DEFAULT 1.1;

-- Add PR size thresholds
ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS small_pr_lines INTEGER NOT NULL DEFAULT 50;

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS medium_pr_max_lines INTEGER NOT NULL DEFAULT 200;

-- Add PR time targets
ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS first_review_target_hours INTEGER NOT NULL DEFAULT 4;

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS merge_time_target_hours INTEGER NOT NULL DEFAULT 24;

-- Add PR filters
ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS include_draft_prs_default BOOLEAN NOT NULL DEFAULT false;

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS include_closed_prs_default BOOLEAN NOT NULL DEFAULT true;

-- Add exclusion defaults
ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS excluded_extensions_default VARCHAR(1000) NOT NULL DEFAULT '.min.js,.min.css,.lock,.svg,.png,.jpg,.jpeg,.gif,.ico,.woff,.woff2,.ttf,.eot,.map,.pdf';

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS excluded_paths_default VARCHAR(2000) NOT NULL DEFAULT 'node_modules/,vendor/,dist/,build/,.git/,__pycache__/,.idea/,.vscode/,target/,bin/,obj/';

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS max_file_size_kb_default INTEGER NOT NULL DEFAULT 1024;

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS max_lines_per_file_default INTEGER NOT NULL DEFAULT 10000;

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS exclude_merge_commits_default BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS exclude_bot_commits_default BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS bot_patterns_default VARCHAR(500) NOT NULL DEFAULT 'dependabot,renovate,github-actions,semantic-release,snyk-bot,greenkeeper';

-- Add inactive threshold
ALTER TABLE global_analysis_settings 
ADD COLUMN IF NOT EXISTS inactive_threshold_days INTEGER NOT NULL DEFAULT 30;

-- Remove old max_file_size_mb (replaced by max_file_size_kb_default)
ALTER TABLE global_analysis_settings DROP COLUMN IF EXISTS max_file_size_mb;

-- ============================================================
-- Update development_analyses
-- ============================================================

-- Remove legacy_threshold_days
ALTER TABLE development_analyses DROP COLUMN IF EXISTS legacy_threshold_days;

-- Add help_others_multiplier
ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS help_others_multiplier DOUBLE PRECISION;

-- Add PR size thresholds
ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS small_pr_lines INTEGER;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS medium_pr_max_lines INTEGER;

-- Add PR time targets
ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS first_review_target_hours INTEGER;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS merge_time_target_hours INTEGER;

-- Add PR filters
ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS include_draft_prs BOOLEAN;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS include_closed_prs BOOLEAN;

-- Add exclusion config fields
ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS excluded_extensions VARCHAR(1000);

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS excluded_paths VARCHAR(2000);

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS max_file_size_kb INTEGER;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS max_lines_per_file INTEGER;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS exclude_merge_commits BOOLEAN;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS exclude_bot_commits BOOLEAN;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS bot_patterns VARCHAR(500);

-- Add scheduler fields
ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS analysis_start_date DATE;

ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS inactive_threshold_days INTEGER;

-- Remove wizard columns
ALTER TABLE development_analyses DROP COLUMN IF EXISTS wizard_step;
ALTER TABLE development_analyses DROP COLUMN IF EXISTS wizard_completed;

-- ============================================================
-- Update indexes
-- ============================================================
DROP INDEX IF EXISTS idx_analysis_datasource;
DROP INDEX IF EXISTS idx_analysis_status;
DROP INDEX IF EXISTS idx_analysis_wizard_completed;
DROP INDEX IF EXISTS idx_analysis_next_sync;
DROP INDEX IF EXISTS idx_analysis_created_by;

CREATE INDEX IF NOT EXISTS idx_dev_analysis_datasource ON development_analyses(datasource_id);
CREATE INDEX IF NOT EXISTS idx_dev_analysis_status ON development_analyses(status);
CREATE INDEX IF NOT EXISTS idx_dev_analysis_next_sync ON development_analyses(next_sync_at) WHERE scheduler_enabled = true;
CREATE INDEX IF NOT EXISTS idx_dev_analysis_created_by ON development_analyses(created_by);

-- ============================================================
-- Comments
-- ============================================================
COMMENT ON COLUMN development_analyses.churn_threshold_days IS 'Threshold for work type classification. Within threshold = churn/help_others, beyond = refactor';
COMMENT ON COLUMN development_analyses.help_others_multiplier IS 'Multiplier for code modified by different author within threshold';
COMMENT ON COLUMN development_analyses.excluded_extensions IS 'Comma-separated file extensions to exclude';
COMMENT ON COLUMN development_analyses.excluded_paths IS 'Comma-separated paths to exclude';
COMMENT ON COLUMN development_analyses.bot_patterns IS 'Comma-separated bot name patterns to exclude';
COMMENT ON COLUMN development_analyses.analysis_start_date IS 'Custom start date for analysis. Overrides initial_sync_days if set';
COMMENT ON COLUMN development_analyses.inactive_threshold_days IS 'Days without commits to mark repo as inactive';
