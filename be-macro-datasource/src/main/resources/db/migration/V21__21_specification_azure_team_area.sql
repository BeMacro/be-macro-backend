-- V21: Azure DevOps Team and Area Path support for Specification Analysis
-- Adds team column and analysis_area_paths table for Azure-specific filtering

-- Add team column to specification_analysis
ALTER TABLE specification_analysis
    ADD COLUMN IF NOT EXISTS team VARCHAR(255);

-- Create table for area paths (Azure DevOps area filtering)
CREATE TABLE IF NOT EXISTS analysis_area_paths (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    area_path VARCHAR(1000) NOT NULL,
    PRIMARY KEY (analysis_id, area_path)
);

-- Create index for team on specification_analysis
CREATE INDEX IF NOT EXISTS idx_specification_analysis_team
    ON specification_analysis(team);
