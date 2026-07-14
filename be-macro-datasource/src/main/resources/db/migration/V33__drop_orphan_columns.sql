-- Drop orphan columns and table with no JPA entity mappings

-- legacy_threshold_days: no entity field on DevelopmentAnalysis
ALTER TABLE development_analyses DROP COLUMN IF EXISTS legacy_threshold_days;

-- review_time_target_hours: no entity field on DevelopmentAnalysis
ALTER TABLE development_analyses DROP COLUMN IF EXISTS review_time_target_hours;

-- analysis_rule_selections: no JPA entity maps to this table
DROP INDEX IF EXISTS idx_analysis_rule_selections_analysis;
DROP INDEX IF EXISTS idx_analysis_rule_selections_rule;
DROP TABLE IF EXISTS analysis_rule_selections;