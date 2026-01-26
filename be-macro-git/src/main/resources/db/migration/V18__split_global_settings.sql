-- V18: Split global_analysis_settings into separate tables and rename to global_development_analysis_settings

-- 1. Create new tables for sub-entities
CREATE TABLE IF NOT EXISTS efficiency_settings (
    id UUID PRIMARY KEY,
    churn_threshold_days INTEGER,
    new_work_multiplier DOUBLE PRECISION,
    refactor_multiplier DOUBLE PRECISION,
    churn_multiplier DOUBLE PRECISION,
    help_others_multiplier DOUBLE PRECISION,
    addition_multiplier DOUBLE PRECISION,
    deletion_multiplier DOUBLE PRECISION
);

CREATE TABLE IF NOT EXISTS pr_settings (
    id UUID PRIMARY KEY,
    small_pr_lines INTEGER,
    medium_pr_max_lines INTEGER,
    large_pr_lines INTEGER,
    first_review_target_hours INTEGER,
    merge_time_target_hours INTEGER,
    include_draft_prs BOOLEAN,
    include_closed_prs BOOLEAN
);

CREATE TABLE IF NOT EXISTS exclusion_settings (
    id UUID PRIMARY KEY,
    excluded_extensions VARCHAR(1000),
    excluded_paths VARCHAR(2000),
    max_file_size_kb INTEGER,
    max_lines_per_file INTEGER,
    exclude_merge_commits BOOLEAN,
    exclude_bot_commits BOOLEAN,
    bot_patterns VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS scheduler_settings (
    id UUID PRIMARY KEY,
    scheduler_enabled BOOLEAN,
    fetch_interval_minutes INTEGER,
    reanalysis_interval_hours INTEGER,
    initial_sync_days INTEGER,
    inactive_threshold_days INTEGER,
    max_retries INTEGER,
    retry_delay_ms BIGINT
);

CREATE TABLE IF NOT EXISTS work_schedule_settings (
    id UUID PRIMARY KEY,
    timezone VARCHAR(50) NOT NULL DEFAULT 'UTC',
    work_days VARCHAR(255) NOT NULL DEFAULT 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY',
    work_start_time TIME NOT NULL DEFAULT '09:00:00',
    work_end_time TIME NOT NULL DEFAULT '18:00:00',
    week_start_day VARCHAR(20) NOT NULL DEFAULT 'MONDAY'
);

-- 2. Create the new main table
CREATE TABLE IF NOT EXISTS global_development_analysis_settings (
    id UUID PRIMARY KEY,
    efficiency_settings_id UUID REFERENCES efficiency_settings(id),
    pr_settings_id UUID REFERENCES pr_settings(id),
    exclusion_settings_id UUID REFERENCES exclusion_settings(id),
    scheduler_settings_id UUID REFERENCES scheduler_settings(id),
    work_schedule_settings_id UUID REFERENCES work_schedule_settings(id),

    max_commits_per_run INTEGER NOT NULL DEFAULT 5000,
    batch_size INTEGER NOT NULL DEFAULT 100,

    churn_threshold_override_allowed BOOLEAN NOT NULL DEFAULT true,
    work_type_multipliers_override_allowed BOOLEAN NOT NULL DEFAULT true,
    file_operations_override_allowed BOOLEAN NOT NULL DEFAULT true,
    file_exclusions_override_allowed BOOLEAN NOT NULL DEFAULT true,
    commit_exclusions_override_allowed BOOLEAN NOT NULL DEFAULT true,
    pr_size_override_allowed BOOLEAN NOT NULL DEFAULT true,
    pr_time_targets_override_allowed BOOLEAN NOT NULL DEFAULT true,
    pr_filters_override_allowed BOOLEAN NOT NULL DEFAULT true,
    scheduler_override_allowed BOOLEAN NOT NULL DEFAULT true,
    bottleneck_rules_override_allowed BOOLEAN NOT NULL DEFAULT true,
    work_schedule_override_allowed BOOLEAN NOT NULL DEFAULT true,

    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_by VARCHAR(255)
);

-- 3. Migrate data from old table (if exists)
-- This assumes a single row in global_analysis_settings which is typical for global settings
DO $$
DECLARE
    old_record RECORD;
    eff_id UUID := gen_random_uuid();
    pr_id UUID := gen_random_uuid();
    excl_id UUID := gen_random_uuid();
    sched_id UUID := gen_random_uuid();
    work_id UUID := gen_random_uuid();
    main_id UUID := gen_random_uuid();
BEGIN
    SELECT * INTO old_record FROM global_analysis_settings LIMIT 1;

    IF FOUND THEN
        -- Insert Efficiency Settings
        INSERT INTO efficiency_settings (id, churn_threshold_days, new_work_multiplier, refactor_multiplier, churn_multiplier, help_others_multiplier, addition_multiplier, deletion_multiplier)
        VALUES (eff_id, old_record.churn_threshold_days, old_record.new_work_multiplier, old_record.refactor_multiplier, old_record.churn_multiplier, old_record.help_others_multiplier, old_record.addition_multiplier, old_record.deletion_multiplier);

        -- Insert PR Settings
        INSERT INTO pr_settings (id, small_pr_lines, medium_pr_max_lines, large_pr_lines, first_review_target_hours, merge_time_target_hours, include_draft_prs, include_closed_prs)
        VALUES (pr_id, old_record.small_pr_lines, old_record.medium_pr_max_lines, old_record.large_pr_lines, old_record.first_review_target_hours, old_record.merge_time_target_hours, old_record.include_draft_prs_default, old_record.include_closed_prs_default);

        -- Insert Exclusion Settings
        INSERT INTO exclusion_settings (id, excluded_extensions, excluded_paths, max_file_size_kb, max_lines_per_file, exclude_merge_commits, exclude_bot_commits, bot_patterns)
        VALUES (excl_id, old_record.excluded_extensions_default, old_record.excluded_paths_default, old_record.max_file_size_kb_default, old_record.max_lines_per_file_default, old_record.exclude_merge_commits_default, old_record.exclude_bot_commits_default, old_record.bot_patterns_default);

        -- Insert Scheduler Settings
        INSERT INTO scheduler_settings (id, scheduler_enabled, fetch_interval_minutes, reanalysis_interval_hours, initial_sync_days, inactive_threshold_days, max_retries, retry_delay_ms)
        VALUES (sched_id, old_record.scheduler_enabled_default, old_record.fetch_interval_minutes, old_record.reanalysis_interval_hours, old_record.initial_sync_days, old_record.inactive_threshold_days, old_record.max_retries, old_record.retry_delay_ms);

        -- Insert Work Schedule Settings (Default values)
        INSERT INTO work_schedule_settings (id) VALUES (work_id);

        -- Insert Main Settings
        INSERT INTO global_development_analysis_settings (id, efficiency_settings_id, pr_settings_id, exclusion_settings_id, scheduler_settings_id, work_schedule_settings_id, max_commits_per_run, batch_size, churn_threshold_override_allowed, work_type_multipliers_override_allowed, file_operations_override_allowed, file_exclusions_override_allowed, commit_exclusions_override_allowed, pr_size_override_allowed, pr_time_targets_override_allowed, pr_filters_override_allowed, scheduler_override_allowed, bottleneck_rules_override_allowed, work_schedule_override_allowed, created_at, updated_at, updated_by)
        VALUES (main_id, eff_id, pr_id, excl_id, sched_id, work_id, old_record.max_commits_per_run, old_record.batch_size, old_record.churn_threshold_override_allowed, old_record.work_type_multipliers_override_allowed, old_record.file_operations_override_allowed, old_record.file_exclusions_override_allowed, old_record.commit_exclusions_override_allowed, old_record.pr_size_override_allowed, old_record.pr_time_targets_override_allowed, old_record.pr_filters_override_allowed, old_record.scheduler_override_allowed, old_record.bottleneck_rules_override_allowed, true, old_record.created_at, old_record.updated_at, old_record.updated_by);
    END IF;
END $$;

-- 4. Drop old table
DROP TABLE IF EXISTS global_analysis_settings;
