-- Per-analysis rule overrides (by rule_code)
CREATE TABLE IF NOT EXISTS development_analysis_rule_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    analysis_id UUID NOT NULL REFERENCES development_analyses(id) ON DELETE CASCADE,
    rule_code VARCHAR(50) NOT NULL,
    enabled BOOLEAN,
    threshold DOUBLE PRECISION,
    warning_threshold DOUBLE PRECISION,
    critical_threshold DOUBLE PRECISION,
    CONSTRAINT uk_analysis_rule UNIQUE (analysis_id, rule_code)
);

CREATE INDEX IF NOT EXISTS idx_dev_analysis_rule_configs_analysis_id ON development_analysis_rule_configs(analysis_id);

-- Excluded commits per analysis
CREATE TABLE IF NOT EXISTS excluded_commits (
    id BIGSERIAL PRIMARY KEY,
    analysis_id UUID NOT NULL REFERENCES development_analyses(id) ON DELETE CASCADE,
    commit_sha VARCHAR(40) NOT NULL,
    excluded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    excluded_by VARCHAR(255),
    reason VARCHAR(500),
    CONSTRAINT uq_excluded_commits_analysis_sha UNIQUE (analysis_id, commit_sha)
);

CREATE INDEX IF NOT EXISTS idx_excluded_commits_analysis_id ON excluded_commits(analysis_id);

-- Work schedule config (settings module)
CREATE TABLE IF NOT EXISTS work_schedule_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    context_name VARCHAR(255) NOT NULL UNIQUE,
    timezone VARCHAR(255) NOT NULL,
    shift_start TIME NOT NULL,
    shift_end TIME NOT NULL,
    week_start_day VARCHAR(50) NOT NULL,
    allow_override BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS work_schedule_days (
    schedule_id UUID NOT NULL REFERENCES work_schedule_config(id),
    day_of_week VARCHAR(50) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_work_schedule_context ON work_schedule_config(context_name);
