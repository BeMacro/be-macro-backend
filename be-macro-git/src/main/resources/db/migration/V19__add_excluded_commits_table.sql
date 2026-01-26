-- V19: Add excluded_commits table for per-analysis commit exclusion
-- Allows users to exclude specific commits from metric calculations

CREATE TABLE excluded_commits (
    id BIGSERIAL PRIMARY KEY,
    analysis_id UUID NOT NULL,
    commit_sha VARCHAR(40) NOT NULL,
    excluded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    excluded_by VARCHAR(255),
    reason VARCHAR(500),
    
    -- Foreign key to development_analyses
    CONSTRAINT fk_excluded_commits_analysis 
        FOREIGN KEY (analysis_id) 
        REFERENCES development_analyses(id) 
        ON DELETE CASCADE,
    
    -- Each commit can only be excluded once per analysis
    CONSTRAINT uq_excluded_commits_analysis_sha 
        UNIQUE (analysis_id, commit_sha)
);

-- Index for efficient lookups
CREATE INDEX idx_excluded_commits_analysis_id ON excluded_commits(analysis_id);

COMMENT ON TABLE excluded_commits IS 'Tracks commits excluded from metric calculations per analysis';
COMMENT ON COLUMN excluded_commits.commit_sha IS 'Full SHA of the excluded commit';
COMMENT ON COLUMN excluded_commits.excluded_by IS 'User who excluded the commit';
COMMENT ON COLUMN excluded_commits.reason IS 'Optional reason for exclusion';
