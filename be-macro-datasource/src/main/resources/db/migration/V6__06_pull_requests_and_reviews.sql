-- Pull requests
CREATE TABLE IF NOT EXISTS pull_requests (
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
    development_analysis_id UUID,
    CONSTRAINT uq_pr_datasource_external UNIQUE (datasource_id, external_id)
);

CREATE INDEX IF NOT EXISTS idx_pr_datasource ON pull_requests(datasource_id);
CREATE INDEX IF NOT EXISTS idx_pr_state ON pull_requests(state);
CREATE INDEX IF NOT EXISTS idx_pr_updated_at ON pull_requests(updated_at);
CREATE INDEX IF NOT EXISTS idx_pr_created_at ON pull_requests(created_at);
CREATE INDEX IF NOT EXISTS idx_pr_commit_shas ON pull_requests USING GIN (commit_shas);
CREATE INDEX IF NOT EXISTS idx_pr_author_email ON pull_requests ((author->>'email'));
CREATE INDEX IF NOT EXISTS idx_pr_analysis_id ON pull_requests(development_analysis_id);

-- Reviews
CREATE TABLE IF NOT EXISTS pull_request_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pull_request_id UUID NOT NULL,
    external_id VARCHAR(100),
    reviewer JSONB NOT NULL,
    state VARCHAR(20) NOT NULL,
    body TEXT,
    submitted_at TIMESTAMPTZ,
    FOREIGN KEY (pull_request_id) REFERENCES pull_requests(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_review_pr ON pull_request_reviews(pull_request_id);
CREATE INDEX IF NOT EXISTS idx_review_state ON pull_request_reviews(state);

-- PR sync state
CREATE TABLE IF NOT EXISTS pull_request_sync_state (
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

CREATE INDEX IF NOT EXISTS idx_sync_state_datasource ON pull_request_sync_state(datasource_id);
CREATE INDEX IF NOT EXISTS idx_sync_state_status ON pull_request_sync_state(status);
