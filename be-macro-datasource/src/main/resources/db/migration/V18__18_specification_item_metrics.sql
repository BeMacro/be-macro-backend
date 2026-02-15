-- Create specification_items table for storing work items from Jira/Azure Boards
-- This table stores synced work items with their metrics for flow analysis

CREATE TABLE IF NOT EXISTS specification_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    external_id VARCHAR(255) NOT NULL,
    item_key VARCHAR(255) NOT NULL,
    title VARCHAR(1000),
    item_type VARCHAR(255) NOT NULL,
    state VARCHAR(255) NOT NULL,
    mapped_phase VARCHAR(50),
    assignee VARCHAR(255),
    story_points DOUBLE PRECISION,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    resolved_at TIMESTAMP,
    cycle_time_days DOUBLE PRECISION,
    lead_time_days DOUBLE PRECISION,
    is_defect BOOLEAN DEFAULT FALSE,
    time_in_backlog_days DOUBLE PRECISION,
    time_in_progress_days DOUBLE PRECISION,
    first_in_progress_at TIMESTAMP,
    regression_count INTEGER DEFAULT 0,
    web_url VARCHAR(2000),
    priority VARCHAR(100)
);

-- Add indexes for common query patterns
CREATE INDEX IF NOT EXISTS idx_specification_items_analysis_id ON specification_items(analysis_id);
CREATE INDEX IF NOT EXISTS idx_specification_items_external_id ON specification_items(analysis_id, external_id);
CREATE INDEX IF NOT EXISTS idx_specification_items_phase ON specification_items(mapped_phase);
CREATE INDEX IF NOT EXISTS idx_specification_items_updated_at ON specification_items(updated_at);
CREATE INDEX IF NOT EXISTS idx_specification_items_is_defect ON specification_items(is_defect);
CREATE INDEX IF NOT EXISTS idx_specification_items_state ON specification_items(state);
