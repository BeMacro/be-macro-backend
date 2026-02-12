-- Add batch_size column to development_analyses for AnalysisSettings embeddable
ALTER TABLE development_analyses ADD COLUMN IF NOT EXISTS batch_size INTEGER;
