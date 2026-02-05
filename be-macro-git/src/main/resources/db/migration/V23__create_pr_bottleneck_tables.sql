-- Migration: Create PR Bottleneck Tables
-- This migration adds tables for PR bottleneck detection and tracking

-- 1. Create pull_request_commits junction table
-- This table stores the relationship between PRs and commits without re-calculation
CREATE TABLE IF NOT EXISTS pull_request_commits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pr_id UUID NOT NULL,
    commit_sha VARCHAR(40) NOT NULL,
    order_index INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_pr_commit UNIQUE (pr_id, commit_sha),
    CONSTRAINT fk_pr_commits_pr FOREIGN KEY (pr_id) REFERENCES pull_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_pr_commits_commit FOREIGN KEY (commit_sha) REFERENCES commits(sha) ON DELETE CASCADE
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_pr_commits_pr ON pull_request_commits(pr_id);
CREATE INDEX IF NOT EXISTS idx_pr_commits_commit ON pull_request_commits(commit_sha);

-- 2. Create pr_bottlenecks table
-- This table stores aggregated bottleneck metrics for PRs
CREATE TABLE IF NOT EXISTS pr_bottlenecks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pr_id UUID NOT NULL,
    bottleneck_type VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    total_commits INTEGER NOT NULL,
    affected_commits INTEGER NOT NULL,
    affected_percentage DECIMAL(5,2) NOT NULL,
    affected_commit_shas JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_pr_bottleneck UNIQUE (pr_id, bottleneck_type),
    CONSTRAINT fk_pr_bottlenecks_pr FOREIGN KEY (pr_id) REFERENCES pull_requests(id) ON DELETE CASCADE
);

-- Indexes for performance and filtering
CREATE INDEX IF NOT EXISTS idx_pr_bottlenecks_pr ON pr_bottlenecks(pr_id);
CREATE INDEX IF NOT EXISTS idx_pr_bottlenecks_type ON pr_bottlenecks(bottleneck_type);

-- 3. Create file_churn_metrics table
-- This table tracks file-level churn metrics for hotspot detection
CREATE TABLE IF NOT EXISTS file_churn_metrics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    analysis_id UUID NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    period_start TIMESTAMP NOT NULL,
    period_end TIMESTAMP NOT NULL,
    change_count INTEGER NOT NULL,
    unique_authors JSONB NOT NULL,
    lines_changed INTEGER,
    risk_level VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_file_churn_period UNIQUE (analysis_id, file_path, period_start, period_end),
    CONSTRAINT fk_file_churn_analysis FOREIGN KEY (analysis_id) REFERENCES development_analyses(id)
);

-- Indexes for performance and filtering
CREATE INDEX IF NOT EXISTS idx_file_churn_analysis ON file_churn_metrics(analysis_id);
CREATE INDEX IF NOT EXISTS idx_file_churn_file ON file_churn_metrics(file_path);
CREATE INDEX IF NOT EXISTS idx_file_churn_period ON file_churn_metrics(period_end);

-- 4. Add new columns to pull_requests table
-- PR-level flags and bottleneck tracking
ALTER TABLE pull_requests
ADD COLUMN IF NOT EXISTS has_merge_conflicts BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS mergeable_state VARCHAR(50),
ADD COLUMN IF NOT EXISTS conflicts_checked_at TIMESTAMP,

ADD COLUMN IF NOT EXISTS is_quick_fix BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS quick_fix_pattern_matched VARCHAR(255),

ADD COLUMN IF NOT EXISTS hotspot_file_count INTEGER DEFAULT 0,
ADD COLUMN IF NOT EXISTS hotspot_files JSONB,

ADD COLUMN IF NOT EXISTS bottlenecks JSONB;

-- Indexes for filtering by flags
CREATE INDEX IF NOT EXISTS idx_pr_quick_fix ON pull_requests(is_quick_fix) WHERE is_quick_fix = TRUE;
CREATE INDEX IF NOT EXISTS idx_pr_conflicts ON pull_requests(has_merge_conflicts) WHERE has_merge_conflicts = TRUE;
CREATE INDEX IF NOT EXISTS idx_pr_hotspots ON pull_requests(hotspot_file_count) WHERE hotspot_file_count > 0;

-- Comments for documentation
COMMENT ON TABLE pull_request_commits IS 'Junction table linking PRs to commits with chronological order';
COMMENT ON TABLE pr_bottlenecks IS 'Aggregated bottleneck metrics for PRs calculated from commits';
COMMENT ON TABLE file_churn_metrics IS 'File-level churn metrics for hotspot detection';

COMMENT ON COLUMN pr_bottlenecks.bottleneck_type IS 'Type of bottleneck: HIGH_CHURN, LARGE_COMMITS, WORK_TYPE_IMBALANCE, MIXED_BOTTLENECKS';
COMMENT ON COLUMN pr_bottlenecks.severity IS 'Severity level: INFO, WARNING, CRITICAL';
COMMENT ON COLUMN pr_bottlenecks.affected_commit_shas IS 'List of affected commit SHAs (max 100) for drill-down';

COMMENT ON COLUMN pull_requests.has_merge_conflicts IS 'Whether PR has merge conflicts (from Git API)';
COMMENT ON COLUMN pull_requests.mergeable_state IS 'Mergeable state from API: clean, dirty, unstable, unknown';
COMMENT ON COLUMN pull_requests.is_quick_fix IS 'Whether PR title matches quick fix pattern';
COMMENT ON COLUMN pull_requests.hotspot_file_count IS 'Number of high-churn files in this PR';
COMMENT ON COLUMN pull_requests.bottlenecks IS 'Array of bottleneck type strings detected for this PR';
