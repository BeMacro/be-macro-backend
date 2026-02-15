-- V20: Multi-project support for Specification Analysis
-- Adds selection_mode, filter_mode, project_keys collection, and board_type
-- Follows Git module pattern for consistency

-- Add selection_mode column to specification_analysis
-- Values: ALL_ACCESSIBLE, FILTER_BY_PROJECT, SINGLE_PROJECT
ALTER TABLE specification_analysis
    ADD COLUMN IF NOT EXISTS selection_mode VARCHAR(50) DEFAULT 'SINGLE_PROJECT';

-- Add filter_mode column to specification_analysis
-- Values: project_all, project_board (similar to Git's filterMode)
ALTER TABLE specification_analysis
    ADD COLUMN IF NOT EXISTS filter_mode VARCHAR(50);

-- Add board_type column to specification_analysis
-- Values: scrum, kanban (methodology)
ALTER TABLE specification_analysis
    ADD COLUMN IF NOT EXISTS board_type VARCHAR(50);

-- Create table for multiple project keys (MULTI_PROJECT mode)
CREATE TABLE IF NOT EXISTS analysis_project_keys (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    project_key VARCHAR(255) NOT NULL,
    PRIMARY KEY (analysis_id, project_key)
);

-- Add project_key column to specification_items (to track item origin)
ALTER TABLE specification_items
    ADD COLUMN IF NOT EXISTS project_key VARCHAR(255);

-- Create index for project_key on specification_items
CREATE INDEX IF NOT EXISTS idx_specification_items_project_key
    ON specification_items(project_key);

-- Create index for selection_mode on specification_analysis
CREATE INDEX IF NOT EXISTS idx_specification_analysis_selection_mode
    ON specification_analysis(selection_mode);
