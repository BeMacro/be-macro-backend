-- V17: Add table for development analysis bottleneck rule overrides

CREATE TABLE IF NOT EXISTS development_analysis_rule_configs (
    id UUID PRIMARY KEY,
    analysis_id UUID NOT NULL REFERENCES development_analyses(id) ON DELETE CASCADE,
    rule_code VARCHAR(50) NOT NULL,
    enabled BOOLEAN,
    threshold DOUBLE PRECISION,
    warning_threshold DOUBLE PRECISION,
    critical_threshold DOUBLE PRECISION,

    CONSTRAINT uk_analysis_rule UNIQUE (analysis_id, rule_code)
);

CREATE INDEX idx_dev_analysis_rule_configs_analysis_id ON development_analysis_rule_configs(analysis_id);
