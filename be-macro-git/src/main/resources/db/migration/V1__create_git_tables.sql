-- Flyway migration for Git Service tables
-- V1__create_git_tables.sql

-- Commits table
CREATE TABLE IF NOT EXISTS commits (
    sha VARCHAR(40) PRIMARY KEY,
    datasource_id UUID NOT NULL,
    repository_full_name VARCHAR(255),
    message TEXT,
    author JSONB NOT NULL,
    committer JSONB,
    author_date TIMESTAMPTZ NOT NULL,
    committer_date TIMESTAMPTZ,
    parent_shas TEXT[],
    is_merge_commit BOOLEAN DEFAULT FALSE,
    is_revert_commit BOOLEAN DEFAULT FALSE,
    reverted_commit_sha VARCHAR(40),
    is_reverted BOOLEAN DEFAULT FALSE,
    reverted_by_commit_sha VARCHAR(40),
    branch_name VARCHAR(255),
    web_url VARCHAR(512),
    platform VARCHAR(20),
    raw_json JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- Indexes for commits
CREATE INDEX IF NOT EXISTS idx_commit_datasource ON commits(datasource_id);
CREATE INDEX IF NOT EXISTS idx_commit_author_date ON commits(author_date);
CREATE INDEX IF NOT EXISTS idx_commit_branch ON commits(branch_name);
CREATE INDEX IF NOT EXISTS idx_commit_author_email ON commits USING GIN ((author->>'email'));

-- File changes table
CREATE TABLE IF NOT EXISTS file_changes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    commit_sha VARCHAR(40) NOT NULL,
    file_path VARCHAR(1000) NOT NULL,
    change_type VARCHAR(20) NOT NULL,
    old_file_path VARCHAR(1000),
    changed_lines JSONB DEFAULT '[]',
    created_at TIMESTAMPTZ DEFAULT NOW(),
    
    CONSTRAINT fk_file_change_commit FOREIGN KEY (commit_sha) 
        REFERENCES commits(sha) ON DELETE CASCADE
);

-- Indexes for file_changes
CREATE INDEX IF NOT EXISTS idx_file_change_commit ON file_changes(commit_sha);
CREATE INDEX IF NOT EXISTS idx_file_change_path ON file_changes(file_path);

-- Comments
COMMENT ON TABLE commits IS 'Git commits with raw blame data for analysis';
COMMENT ON TABLE file_changes IS 'File changes within commits with line-level blame data';
COMMENT ON COLUMN commits.raw_json IS 'Full API response for future extensibility';
COMMENT ON COLUMN file_changes.changed_lines IS 'JSONB array of ChangedLine objects with blame state';
