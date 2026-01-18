-- ============================================================
-- V2: Create Coding Analysis and Settings Tables
-- ============================================================

-- Global Coding Analysis Settings (singleton table)
CREATE TABLE global_coding_analysis_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    -- Thresholds
    legacy_threshold_days INTEGER NOT NULL DEFAULT 90,
    churn_threshold_days INTEGER NOT NULL DEFAULT 21,
    large_pr_lines INTEGER NOT NULL DEFAULT 400,
    review_time_target_hours INTEGER NOT NULL DEFAULT 24,

    -- Multipliers
    churn_multiplier DOUBLE PRECISION NOT NULL DEFAULT 0.7,
    new_work_multiplier DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    refactor_multiplier DOUBLE PRECISION NOT NULL DEFAULT 0.8,
    addition_multiplier DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    deletion_multiplier DOUBLE PRECISION NOT NULL DEFAULT 0.5,

    -- Scheduler defaults
    fetch_interval_minutes INTEGER NOT NULL DEFAULT 15,
    reanalysis_interval_hours INTEGER NOT NULL DEFAULT 24,
    initial_sync_days INTEGER NOT NULL DEFAULT 730,
    max_retries INTEGER NOT NULL DEFAULT 3,
    retry_delay_ms BIGINT NOT NULL DEFAULT 60000,
    scheduler_enabled_default BOOLEAN NOT NULL DEFAULT true,

    -- Analysis defaults
    max_commits_per_run INTEGER NOT NULL DEFAULT 5000,
    batch_size INTEGER NOT NULL DEFAULT 100,
    max_file_size_mb INTEGER NOT NULL DEFAULT 10,

    -- Metadata
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by VARCHAR(255)
);

-- Ensure only one row exists
CREATE UNIQUE INDEX idx_global_settings_singleton ON global_coding_analysis_settings ((true));

-- Initialize with default settings
INSERT INTO global_coding_analysis_settings (id) VALUES (gen_random_uuid());

-- ============================================================
-- Coding Analysis (main entity)
-- ============================================================
CREATE TABLE coding_analyses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    -- Datasource reference (power source)
    datasource_id UUID NOT NULL,

    -- Basic info
    name VARCHAR(255) NOT NULL,
    description TEXT,
    platform VARCHAR(50) NOT NULL,
    organization VARCHAR(255) NOT NULL,
    repository_full_name VARCHAR(500) NOT NULL,
    repository_url VARCHAR(1000) NOT NULL,
    default_branch VARCHAR(255),

    -- Status
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',

    -- Analysis Settings (embedded, nullable = inherit from global)
    legacy_threshold_days INTEGER,
    churn_threshold_days INTEGER,
    large_pr_lines INTEGER,
    review_time_target_hours INTEGER,
    churn_multiplier DOUBLE PRECISION,
    new_work_multiplier DOUBLE PRECISION,
    refactor_multiplier DOUBLE PRECISION,
    addition_multiplier DOUBLE PRECISION,
    deletion_multiplier DOUBLE PRECISION,

    -- Scheduler Config (embedded, nullable = inherit from global)
    fetch_interval_minutes INTEGER,
    reanalysis_interval_hours INTEGER,
    initial_sync_days INTEGER,
    scheduler_enabled BOOLEAN,
    max_retries INTEGER,
    retry_delay_ms BIGINT,

    -- Sync state
    last_sync_at TIMESTAMPTZ,
    last_reanalysis_at TIMESTAMPTZ,
    next_sync_at TIMESTAMPTZ,
    total_commits INTEGER DEFAULT 0,
    total_pull_requests INTEGER DEFAULT 0,
    last_error TEXT,

    -- Wizard state
    wizard_step INTEGER DEFAULT 0,
    wizard_completed BOOLEAN DEFAULT false,

    -- Metadata
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(255),

    -- Constraints
    CONSTRAINT uq_analysis_datasource_repo UNIQUE (datasource_id, repository_full_name)
);

-- Indexes for common queries
CREATE INDEX idx_analysis_datasource ON coding_analyses(datasource_id);
CREATE INDEX idx_analysis_status ON coding_analyses(status);
CREATE INDEX idx_analysis_wizard_completed ON coding_analyses(wizard_completed);
CREATE INDEX idx_analysis_next_sync ON coding_analyses(next_sync_at) WHERE scheduler_enabled = true;
CREATE INDEX idx_analysis_created_by ON coding_analyses(created_by);

-- ============================================================
-- Pull Requests
-- ============================================================
CREATE TABLE pull_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    datasource_id UUID NOT NULL,
    external_id VARCHAR(100) NOT NULL,
    number INTEGER,
    title VARCHAR(500),
    description TEXT,
    author JSONB NOT NULL,
    source_branch VARCHAR(255),
    target_branch VARCHAR(255),
    source_repo_full_name VARCHAR(255),
    target_repo_full_name VARCHAR(255),
    state VARCHAR(20) NOT NULL,
    draft BOOLEAN DEFAULT false,
    revert BOOLEAN DEFAULT false,
    reverted_ref VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ,
    merged_at TIMESTAMPTZ,
    closed_at TIMESTAMPTZ,
    merged_by VARCHAR(255),
    merge_commit_sha VARCHAR(40),
    web_url VARCHAR(512),
    provider VARCHAR(50),
    commit_shas TEXT[],

    CONSTRAINT uq_pr_datasource_external UNIQUE (datasource_id, external_id)
);

CREATE INDEX idx_pr_datasource ON pull_requests(datasource_id);
CREATE INDEX idx_pr_state ON pull_requests(state);
CREATE INDEX idx_pr_updated_at ON pull_requests(updated_at);
CREATE INDEX idx_pr_created_at ON pull_requests(created_at);
CREATE INDEX idx_pr_commit_shas ON pull_requests USING GIN (commit_shas);
CREATE INDEX idx_pr_author_email ON pull_requests USING GIN ((author->>'email'));

-- ============================================================
-- Pull Request Reviews
-- ============================================================
CREATE TABLE pull_request_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pull_request_id UUID NOT NULL,
    external_id VARCHAR(100),
    reviewer JSONB NOT NULL,
    state VARCHAR(20) NOT NULL,
    body TEXT,
    submitted_at TIMESTAMPTZ,

    FOREIGN KEY (pull_request_id) REFERENCES pull_requests(id) ON DELETE CASCADE
);

CREATE INDEX idx_review_pr ON pull_request_reviews(pull_request_id);
CREATE INDEX idx_review_state ON pull_request_reviews(state);

-- ============================================================
-- Pull Request Sync State (for incremental sync)
-- ============================================================
CREATE TABLE pull_request_sync_state (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    datasource_id UUID NOT NULL UNIQUE,
    last_sync_at TIMESTAMPTZ,
    last_pr_updated_at TIMESTAMPTZ,
    sync_cursor VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'IDLE',
    last_error TEXT,
    last_sync_count INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_sync_state_datasource ON pull_request_sync_state(datasource_id);
CREATE INDEX idx_sync_state_status ON pull_request_sync_state(status);

-- ============================================================
-- Add coding_analysis_id to existing tables (optional link)
-- ============================================================
ALTER TABLE commits ADD COLUMN IF NOT EXISTS coding_analysis_id UUID;
CREATE INDEX IF NOT EXISTS idx_commit_analysis ON commits(coding_analysis_id);

-- ============================================================
-- Comments for documentation
-- ============================================================
COMMENT ON TABLE global_coding_analysis_settings IS 'Organization-wide default settings for coding analysis. Singleton table.';
COMMENT ON TABLE coding_analyses IS 'Main entity for development/coding analysis. Links datasource to repository analysis.';
COMMENT ON TABLE pull_requests IS 'Pull requests fetched from SCM platforms.';
COMMENT ON TABLE pull_request_reviews IS 'Reviews for pull requests.';
COMMENT ON TABLE pull_request_sync_state IS 'State tracking for incremental PR sync.';

COMMENT ON COLUMN coding_analyses.datasource_id IS 'Reference to datasource (power source for credentials)';
COMMENT ON COLUMN coding_analyses.legacy_threshold_days IS 'Override for global setting. NULL = use global.';
COMMENT ON COLUMN coding_analyses.scheduler_enabled IS 'Override for global setting. NULL = use global default.';
COMMENT ON COLUMN coding_analyses.wizard_step IS '0=not started, 1-5=in progress, 6=ready to complete';
