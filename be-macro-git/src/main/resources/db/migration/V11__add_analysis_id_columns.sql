ALTER TABLE commits ADD COLUMN development_analysis_id UUID;
CREATE INDEX idx_commit_analysis_id ON commits(development_analysis_id);

ALTER TABLE pull_requests ADD COLUMN development_analysis_id UUID;
CREATE INDEX idx_pr_analysis_id ON pull_requests(development_analysis_id);
