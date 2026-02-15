-- Create work_item_source table for storing raw work item data from external systems
-- This table acts as the source of truth (black box) for metric calculations

CREATE TABLE IF NOT EXISTS work_item_source (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    datasource_id UUID NOT NULL REFERENCES datasources(id) ON DELETE CASCADE,
    external_id VARCHAR(255) NOT NULL,
    external_key VARCHAR(255) NOT NULL,
    json_payload TEXT NOT NULL,
    source_updated_at TIMESTAMP NOT NULL,
    fetched_at TIMESTAMP NOT NULL,
    is_dirty BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_work_item_source_datasource_external UNIQUE (datasource_id, external_id)
);

-- Add indexes for common query patterns
CREATE INDEX IF NOT EXISTS idx_work_item_source_datasource_id ON work_item_source(datasource_id);
CREATE INDEX IF NOT EXISTS idx_work_item_source_external_id ON work_item_source(datasource_id, external_id);
CREATE INDEX IF NOT EXISTS idx_work_item_source_is_dirty ON work_item_source(is_dirty);
CREATE INDEX IF NOT EXISTS idx_work_item_source_source_updated_at ON work_item_source(source_updated_at);
