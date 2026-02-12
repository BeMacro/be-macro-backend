-- Add max_commits_per_run column to development_analyses for AnalysisSettings embeddable
ALTER TABLE development_analyses ADD COLUMN IF NOT EXISTS max_commits_per_run INTEGER;
