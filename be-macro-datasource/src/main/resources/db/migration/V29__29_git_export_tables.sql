-- Git Export Jobs Table
-- Stores export job metadata for the git module

CREATE TABLE git_export_jobs (
    id UUID PRIMARY KEY,
    analysis_id UUID NOT NULL,
    widget_type VARCHAR(255) NOT NULL,
    format VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    file_name VARCHAR(500),
    file_size BIGINT,
    content_type VARCHAR(255),
    row_count INTEGER,
    created_by VARCHAR(255) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT false,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    duration_ms BIGINT,
    error_message VARCHAR(2000),
    filters_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX idx_git_export_jobs_created_by ON git_export_jobs (created_by);
CREATE INDEX idx_git_export_jobs_status ON git_export_jobs (status);
CREATE INDEX idx_git_export_jobs_analysis_id ON git_export_jobs (analysis_id);

-- Git Export File Contents Table
-- Stores the actual exported file bytes, separate for lazy loading

CREATE TABLE git_export_file_contents (
    id UUID PRIMARY KEY,
    export_job_id UUID NOT NULL UNIQUE,
    file_data BYTEA NOT NULL,
    CONSTRAINT fk_git_export_file_contents_job FOREIGN KEY (export_job_id)
        REFERENCES git_export_jobs (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX idx_git_export_file_contents_job_id ON git_export_file_contents (export_job_id);

-- Git Export History Table
-- Audit trail for all export operations

CREATE TABLE git_export_history (
    id UUID PRIMARY KEY,
    export_job_id UUID NOT NULL,
    analysis_id UUID NOT NULL,
    widget_type VARCHAR(255) NOT NULL,
    format VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    row_count INTEGER,
    file_size BIGINT,
    duration_ms BIGINT,
    occurred_at TIMESTAMP NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    error_message VARCHAR(2000)
);

CREATE INDEX idx_git_export_history_created_by ON git_export_history (created_by);
CREATE INDEX idx_git_export_history_occurred_at ON git_export_history (occurred_at);
