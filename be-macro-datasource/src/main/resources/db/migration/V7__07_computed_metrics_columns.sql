-- Computed metrics on commits
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_new_work_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_refactor_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_churn_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_help_others_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_deleted_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS contribution_score DOUBLE PRECISION DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS computed_total_additions INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS computed_total_deletions INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS computed_files_changed INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS config_hash VARCHAR(64);
ALTER TABLE commits ADD COLUMN IF NOT EXISTS metrics_calculated_at TIMESTAMP WITH TIME ZONE;

-- Computed metrics on pull_requests
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_coding_minutes BIGINT;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_pickup_minutes BIGINT;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_review_minutes BIGINT;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_merge_minutes BIGINT;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS size_category VARCHAR(20);
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS review_rounds INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS total_comments INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS first_pass_approval BOOLEAN DEFAULT FALSE;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS computed_total_additions INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS computed_total_deletions INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS computed_files_changed INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS commit_count INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_new_work_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_refactor_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_churn_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_help_others_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_deleted_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS contribution_score DOUBLE PRECISION DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS metrics_calculated_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX IF NOT EXISTS idx_commits_config_hash ON commits(config_hash);
CREATE INDEX IF NOT EXISTS idx_commits_metrics_calculated_at ON commits(metrics_calculated_at);
CREATE INDEX IF NOT EXISTS idx_pull_requests_size_category ON pull_requests(size_category);
CREATE INDEX IF NOT EXISTS idx_pull_requests_review_rounds ON pull_requests(review_rounds);
CREATE INDEX IF NOT EXISTS idx_pull_requests_first_pass_approval ON pull_requests(first_pass_approval);
CREATE INDEX IF NOT EXISTS idx_commits_analysis_date ON commits(development_analysis_id, author_date);
CREATE INDEX IF NOT EXISTS idx_pull_requests_datasource_created ON pull_requests(datasource_id, created_at);
