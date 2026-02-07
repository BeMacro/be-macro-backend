-- Global development settings (split tables from start)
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
    retry_delay_ms BIGINT,
    scheduler_check_interval_minutes INTEGER,
    reanalysis_check_interval_minutes INTEGER,
    run_interval_minutes INTEGER
);

CREATE TABLE IF NOT EXISTS work_schedule_settings (
    id UUID PRIMARY KEY,
    timezone VARCHAR(50) NOT NULL DEFAULT 'UTC',
    work_days VARCHAR(255) NOT NULL DEFAULT 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY',
    work_start_time TIME NOT NULL DEFAULT '09:00:00',
    work_end_time TIME NOT NULL DEFAULT '18:00:00',
    week_start_day VARCHAR(20) NOT NULL DEFAULT 'MONDAY'
);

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

-- Development analyses (final name from start)
CREATE TABLE IF NOT EXISTS development_analyses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    datasource_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    platform VARCHAR(50) NOT NULL,
    organization VARCHAR(255),
    repository_full_name VARCHAR(500),
    repository_url VARCHAR(1000),
    default_branch VARCHAR(255),
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    selection_mode VARCHAR(50) DEFAULT 'SINGLE_REPO',
    legacy_threshold_days INTEGER,
    churn_threshold_days INTEGER,
    large_pr_lines INTEGER,
    review_time_target_hours INTEGER,
    churn_multiplier DOUBLE PRECISION,
    new_work_multiplier DOUBLE PRECISION,
    refactor_multiplier DOUBLE PRECISION,
    addition_multiplier DOUBLE PRECISION,
    deletion_multiplier DOUBLE PRECISION,
    help_others_multiplier DOUBLE PRECISION,
    small_pr_lines INTEGER,
    medium_pr_max_lines INTEGER,
    first_review_target_hours INTEGER,
    merge_time_target_hours INTEGER,
    include_draft_prs BOOLEAN,
    include_closed_prs BOOLEAN,
    excluded_extensions VARCHAR(1000),
    excluded_paths VARCHAR(2000),
    max_file_size_kb INTEGER,
    max_lines_per_file INTEGER,
    exclude_merge_commits BOOLEAN,
    exclude_bot_commits BOOLEAN,
    bot_patterns VARCHAR(500),
    fetch_interval_minutes INTEGER,
    reanalysis_interval_hours INTEGER,
    initial_sync_days INTEGER,
    scheduler_enabled BOOLEAN,
    max_retries INTEGER,
    retry_delay_ms BIGINT,
    analysis_start_date DATE,
    inactive_threshold_days INTEGER,
    last_sync_at TIMESTAMPTZ,
    last_reanalysis_at TIMESTAMPTZ,
    next_sync_at TIMESTAMPTZ,
    total_commits INTEGER DEFAULT 0,
    total_pull_requests INTEGER DEFAULT 0,
    last_error TEXT,
    source_displays TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(255),
    CONSTRAINT uq_analysis_datasource_repo UNIQUE (datasource_id, repository_full_name)
);

CREATE INDEX IF NOT EXISTS idx_dev_analysis_datasource ON development_analyses(datasource_id);
CREATE INDEX IF NOT EXISTS idx_dev_analysis_status ON development_analyses(status);
CREATE INDEX IF NOT EXISTS idx_dev_analysis_next_sync ON development_analyses(next_sync_at) WHERE scheduler_enabled = true;
CREATE INDEX IF NOT EXISTS idx_dev_analysis_created_by ON development_analyses(created_by);

-- Link commits to analysis
ALTER TABLE commits ADD COLUMN IF NOT EXISTS development_analysis_id UUID;
CREATE INDEX IF NOT EXISTS idx_commit_analysis_id ON commits(development_analysis_id);
