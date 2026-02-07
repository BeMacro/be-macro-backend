-- PR–commit junction and PR bottleneck tracking
CREATE TABLE IF NOT EXISTS pull_request_commits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pr_id UUID NOT NULL REFERENCES pull_requests(id) ON DELETE CASCADE,
    commit_sha VARCHAR(40) NOT NULL REFERENCES commits(sha) ON DELETE CASCADE,
    order_index INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_pr_commits_pr ON pull_request_commits(pr_id);
CREATE INDEX IF NOT EXISTS idx_pr_commits_commit ON pull_request_commits(commit_sha);

CREATE TABLE IF NOT EXISTS pr_bottlenecks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pr_id UUID NOT NULL REFERENCES pull_requests(id) ON DELETE CASCADE,
    bottleneck_type VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    total_commits INTEGER NOT NULL,
    affected_commits INTEGER NOT NULL,
    affected_percentage DECIMAL(5,2) NOT NULL,
    affected_commit_shas JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_pr_bottleneck UNIQUE (pr_id, bottleneck_type)
);

CREATE INDEX IF NOT EXISTS idx_pr_bottlenecks_pr ON pr_bottlenecks(pr_id);
CREATE INDEX IF NOT EXISTS idx_pr_bottlenecks_type ON pr_bottlenecks(bottleneck_type);

ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS has_merge_conflicts BOOLEAN DEFAULT FALSE;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS mergeable_state VARCHAR(50);
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS conflicts_checked_at TIMESTAMP;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS is_quick_fix BOOLEAN DEFAULT FALSE;
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS quick_fix_pattern_matched VARCHAR(255);
ALTER TABLE pull_requests ADD COLUMN IF NOT EXISTS bottlenecks JSONB;

CREATE INDEX IF NOT EXISTS idx_pr_quick_fix ON pull_requests(is_quick_fix) WHERE is_quick_fix = TRUE;
CREATE INDEX IF NOT EXISTS idx_pr_conflicts ON pull_requests(has_merge_conflicts) WHERE has_merge_conflicts = TRUE;
