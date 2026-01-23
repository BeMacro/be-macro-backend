-- V9: Add selection_mode column to development_analyses table
-- Supports ALL_ACCESSIBLE, FILTER_BY_ORG, SINGLE_REPO modes

-- Add selection_mode column
ALTER TABLE development_analyses 
ADD COLUMN IF NOT EXISTS selection_mode VARCHAR(50) DEFAULT 'SINGLE_REPO';

-- Make organization, repository_full_name, and repository_url nullable
ALTER TABLE development_analyses 
ALTER COLUMN organization DROP NOT NULL;

ALTER TABLE development_analyses 
ALTER COLUMN repository_full_name DROP NOT NULL;

ALTER TABLE development_analyses 
ALTER COLUMN repository_url DROP NOT NULL;

-- Update existing records to have SINGLE_REPO as selection mode
UPDATE development_analyses 
SET selection_mode = 'SINGLE_REPO' 
WHERE selection_mode IS NULL;
