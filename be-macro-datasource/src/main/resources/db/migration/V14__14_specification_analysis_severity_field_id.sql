-- Add columns and tables for SpecificationAnalysis embeddables (safe for DBs created with older V11)
ALTER TABLE specification_analysis
    ADD COLUMN IF NOT EXISTS severity_field_id VARCHAR(255);
ALTER TABLE specification_analysis
    ADD COLUMN IF NOT EXISTS grace_period_hours INTEGER;

-- DefectConfig element collections (if not created by V11)
CREATE TABLE IF NOT EXISTS defect_config_bug_types (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    bug_type VARCHAR(255)
);
CREATE TABLE IF NOT EXISTS defect_config_severity_map (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    source_value VARCHAR(255) NOT NULL,
    internal_severity VARCHAR(50) NOT NULL,
    PRIMARY KEY (analysis_id, source_value)
);

-- IssueTypeConfig element collections
CREATE TABLE IF NOT EXISTS issue_type_config_features (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    issue_type VARCHAR(255)
);
CREATE TABLE IF NOT EXISTS issue_type_config_tasks (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    issue_type VARCHAR(255)
);
CREATE TABLE IF NOT EXISTS issue_type_config_bugs (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id) ON DELETE CASCADE,
    issue_type VARCHAR(255)
);
