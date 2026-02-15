-- V23: Team Metric Providers - Configuration for teams to define metric data sources

-- Team Metric Provider table
CREATE TABLE team_metric_providers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    last_modified_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version BIGINT
);

-- Team Metric Source table (links providers to analyses)
CREATE TABLE team_metric_sources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_id UUID NOT NULL REFERENCES team_metric_providers(id) ON DELETE CASCADE,
    analysis_id UUID NOT NULL,
    analysis_type VARCHAR(50) NOT NULL CHECK (analysis_type IN ('DEVELOPMENT', 'SPECIFICATION')),
    enabled BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    last_modified_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version BIGINT,
    CONSTRAINT uk_provider_analysis UNIQUE (provider_id, analysis_id)
);

-- Indexes for common queries
CREATE INDEX idx_tmp_team ON team_metric_providers(team_id);
CREATE INDEX idx_tmp_enabled ON team_metric_providers(enabled);
CREATE INDEX idx_tms_provider ON team_metric_sources(provider_id);
CREATE INDEX idx_tms_analysis ON team_metric_sources(analysis_id, analysis_type);
CREATE INDEX idx_tms_enabled ON team_metric_sources(enabled);

-- Comment on tables
COMMENT ON TABLE team_metric_providers IS 'Configuration for teams to define metric data sources (DevelopmentAnalysis, SpecificationAnalysis)';
COMMENT ON TABLE team_metric_sources IS 'Links TeamMetricProvider to specific analyses (Development or Specification)';
COMMENT ON COLUMN team_metric_sources.analysis_type IS 'Type of analysis: DEVELOPMENT for Git/SCM, SPECIFICATION for Jira/Azure DevOps';
