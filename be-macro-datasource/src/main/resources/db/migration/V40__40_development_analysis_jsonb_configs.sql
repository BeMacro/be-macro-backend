-- DevelopmentAnalysisJpaEntity was refactored to store settings/exclusion/scheduler
-- config as JSONB blobs, but the columns backing those fields were never added.
ALTER TABLE development_analyses ADD COLUMN IF NOT EXISTS settings JSONB;
ALTER TABLE development_analyses ADD COLUMN IF NOT EXISTS exclusion_config JSONB;
ALTER TABLE development_analyses ADD COLUMN IF NOT EXISTS scheduler_config JSONB;
