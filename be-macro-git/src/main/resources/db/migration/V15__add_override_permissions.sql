-- Add override permission columns to global_analysis_settings table
-- These columns control whether individual analyses can override global settings

-- Efficiency Settings Override Permissions
ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS churn_threshold_override_allowed BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS work_type_multipliers_override_allowed BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS file_operations_override_allowed BOOLEAN NOT NULL DEFAULT true;

-- Exclusions Settings Override Permissions
ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS file_exclusions_override_allowed BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS commit_exclusions_override_allowed BOOLEAN NOT NULL DEFAULT true;

-- PR Settings Override Permissions
ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS pr_size_override_allowed BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS pr_time_targets_override_allowed BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS pr_filters_override_allowed BOOLEAN NOT NULL DEFAULT true;

-- Scheduler Settings Override Permission
ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS scheduler_override_allowed BOOLEAN NOT NULL DEFAULT true;

-- Add comments for documentation
COMMENT ON COLUMN global_analysis_settings.churn_threshold_override_allowed IS 'Allow per-analysis override of churn threshold';
COMMENT ON COLUMN global_analysis_settings.work_type_multipliers_override_allowed IS 'Allow per-analysis override of work type multipliers';
COMMENT ON COLUMN global_analysis_settings.file_operations_override_allowed IS 'Allow per-analysis override of file operations multipliers';
COMMENT ON COLUMN global_analysis_settings.file_exclusions_override_allowed IS 'Allow per-analysis override of file exclusions';
COMMENT ON COLUMN global_analysis_settings.commit_exclusions_override_allowed IS 'Allow per-analysis override of commit exclusions';
COMMENT ON COLUMN global_analysis_settings.pr_size_override_allowed IS 'Allow per-analysis override of PR size thresholds';
COMMENT ON COLUMN global_analysis_settings.pr_time_targets_override_allowed IS 'Allow per-analysis override of PR time targets';
COMMENT ON COLUMN global_analysis_settings.pr_filters_override_allowed IS 'Allow per-analysis override of PR filters';
COMMENT ON COLUMN global_analysis_settings.scheduler_override_allowed IS 'Allow per-analysis override of scheduler settings';
