-- V12: Add computed metrics columns to commits and pull_requests tables
-- These columns store pre-computed metrics for fast retrieval

-- ============================================================
-- COMMIT COMPUTED METRICS
-- ============================================================

-- Work Type Breakdown
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_new_work_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_refactor_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_churn_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_help_others_lines INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS work_type_deleted_lines INTEGER DEFAULT 0;

-- Computed Metrics
ALTER TABLE commits ADD COLUMN IF NOT EXISTS contribution_score DOUBLE PRECISION DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS computed_total_additions INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS computed_total_deletions INTEGER DEFAULT 0;
ALTER TABLE commits ADD COLUMN IF NOT EXISTS computed_files_changed INTEGER DEFAULT 0;

-- Config tracking
ALTER TABLE commits ADD COLUMN IF NOT EXISTS config_hash VARCHAR(64);
ALTER TABLE commits ADD COLUMN IF NOT EXISTS metrics_calculated_at TIMESTAMP WITH TIME ZONE;

-- ============================================================
-- PULL REQUEST COMPUTED METRICS
-- ============================================================

-- Cycle Time Breakdown (in minutes)
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_coding_minutes BIGINT;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_pickup_minutes BIGINT;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_review_minutes BIGINT;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS cycle_time_merge_minutes BIGINT;

-- Size and Review Metrics
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS size_category VARCHAR(20);
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS review_rounds INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS total_comments INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS first_pass_approval BOOLEAN DEFAULT FALSE;

-- Computed Aggregates
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS computed_total_additions INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS computed_total_deletions INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS computed_files_changed INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS commit_count INTEGER DEFAULT 0;

-- Aggregated Work Type from commits
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_new_work_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_refactor_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_churn_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_help_others_lines INTEGER DEFAULT 0;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS agg_work_type_deleted_lines INTEGER DEFAULT 0;

-- Contribution Score
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS contribution_score DOUBLE PRECISION DEFAULT 0;

-- Metrics calculated timestamp
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS metrics_calculated_at TIMESTAMP WITH TIME ZONE;

-- ============================================================
-- INDEXES for performance
-- ============================================================

-- Index for finding commits that need recalculation
CREATE INDEX IF NOT EXISTS idx_commits_config_hash ON commits(config_hash);
CREATE INDEX IF NOT EXISTS idx_commits_metrics_calculated_at ON commits(metrics_calculated_at);

-- Index for PR size category filtering
CREATE INDEX IF NOT EXISTS idx_pull_requests_size_category ON pull_requests(size_category);

-- Index for PR metrics queries
CREATE INDEX IF NOT EXISTS idx_pull_requests_review_rounds ON pull_requests(review_rounds);
CREATE INDEX IF NOT EXISTS idx_pull_requests_first_pass_approval ON pull_requests(first_pass_approval);

-- Composite index for date range queries
CREATE INDEX IF NOT EXISTS idx_commits_analysis_date ON commits(development_analysis_id, author_date);
CREATE INDEX IF NOT EXISTS idx_pull_requests_datasource_created ON pull_requests(datasource_id, created_at);

-- ============================================================
-- COMMENTS
-- ============================================================

COMMENT ON COLUMN commits.work_type_new_work_lines IS 'Number of new lines (no previous history)';
COMMENT ON COLUMN commits.work_type_refactor_lines IS 'Number of lines modifying old code (beyond churn threshold)';
COMMENT ON COLUMN commits.work_type_churn_lines IS 'Number of lines modifying own recent code (within churn threshold)';
COMMENT ON COLUMN commits.work_type_help_others_lines IS 'Number of lines modifying others recent code';
COMMENT ON COLUMN commits.contribution_score IS 'Weighted score based on work type multipliers';
COMMENT ON COLUMN commits.config_hash IS 'MD5 hash of config used for calculation, for staleness detection';

COMMENT ON COLUMN pull_requests.cycle_time_coding_minutes IS 'Time from first commit to PR creation';
COMMENT ON COLUMN pull_requests.cycle_time_pickup_minutes IS 'Time from PR creation to first review';
COMMENT ON COLUMN pull_requests.cycle_time_review_minutes IS 'Time from first review to last approval';
COMMENT ON COLUMN pull_requests.cycle_time_merge_minutes IS 'Time from last approval to merge';
COMMENT ON COLUMN pull_requests.size_category IS 'PR size: SMALL (<50), MEDIUM (50-200), LARGE (200-400), XLARGE (>400)';
COMMENT ON COLUMN pull_requests.review_rounds IS 'Number of review cycles (CHANGES_REQUESTED count + 1)';
COMMENT ON COLUMN pull_requests.first_pass_approval IS 'True if approved without CHANGES_REQUESTED';
