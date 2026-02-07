-- Add development_analysis_id to pull_request_sync_state for analysis-scoped sync and delete.
-- Existing rows may have NULL; new rows are written with analysis id (entity has nullable = false for new data).
ALTER TABLE pull_request_sync_state
    ADD COLUMN IF NOT EXISTS development_analysis_id UUID;

CREATE UNIQUE INDEX IF NOT EXISTS idx_sync_state_analysis
    ON pull_request_sync_state (development_analysis_id)
    WHERE development_analysis_id IS NOT NULL;
