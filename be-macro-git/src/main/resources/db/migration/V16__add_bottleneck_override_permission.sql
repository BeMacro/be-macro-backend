-- Add bottleneck override permission to global_analysis_settings table

ALTER TABLE global_analysis_settings
    ADD COLUMN IF NOT EXISTS bottleneck_rules_override_allowed BOOLEAN NOT NULL DEFAULT true;

COMMENT ON COLUMN global_analysis_settings.bottleneck_rules_override_allowed IS 'Allow per-analysis override of bottleneck rules (atomic rules)';
