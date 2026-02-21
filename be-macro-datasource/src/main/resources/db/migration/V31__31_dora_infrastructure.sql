-- ============================================================================
-- V31: DORA Metrics Infrastructure
-- Creates tables for DORA analyses, deployments, environment configs,
-- deployment sync state, and metric snapshots.
-- ============================================================================

-- 1. DORA Analysis (main entity)
CREATE TABLE dora_analyses (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cicd_datasource_id      UUID NOT NULL REFERENCES datasources(id),
    name                    VARCHAR(255) NOT NULL,
    description             TEXT,
    cicd_platform           VARCHAR(50) NOT NULL,
    project_identifier      VARCHAR(500),
    status                  VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    scheduler_enabled       BOOLEAN NOT NULL DEFAULT true,
    fetch_interval_minutes  INTEGER NOT NULL DEFAULT 60,
    next_sync_at            TIMESTAMPTZ,
    last_sync_at            TIMESTAMPTZ,
    last_error              TEXT,
    total_deployments       BIGINT DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(255)
);

CREATE INDEX idx_dora_analyses_datasource ON dora_analyses(cicd_datasource_id);
CREATE INDEX idx_dora_analyses_status ON dora_analyses(status);

-- 2. DORA <-> DevelopmentAnalysis junction table (Many-to-Many)
CREATE TABLE dora_analysis_development_links (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dora_analysis_id            UUID NOT NULL REFERENCES dora_analyses(id) ON DELETE CASCADE,
    development_analysis_id     UUID NOT NULL REFERENCES development_analyses(id) ON DELETE CASCADE,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(dora_analysis_id, development_analysis_id)
);

CREATE INDEX idx_dora_dev_links_dora ON dora_analysis_development_links(dora_analysis_id);
CREATE INDEX idx_dora_dev_links_dev ON dora_analysis_development_links(development_analysis_id);

-- 3. Environment Config
CREATE TABLE dora_environment_configs (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dora_analysis_id    UUID NOT NULL REFERENCES dora_analyses(id) ON DELETE CASCADE,
    environment_name    VARCHAR(255) NOT NULL,
    environment_type    VARCHAR(50) NOT NULL DEFAULT 'CUSTOM',
    is_production       BOOLEAN NOT NULL DEFAULT false,
    enabled             BOOLEAN NOT NULL DEFAULT true,
    UNIQUE(dora_analysis_id, environment_name)
);

-- 4. Deployments
CREATE TABLE deployments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dora_analysis_id    UUID NOT NULL REFERENCES dora_analyses(id) ON DELETE CASCADE,
    external_id         VARCHAR(500) NOT NULL,
    environment         VARCHAR(255) NOT NULL,
    status              VARCHAR(30) NOT NULL,
    started_at          TIMESTAMPTZ,
    completed_at        TIMESTAMPTZ,
    commit_sha          VARCHAR(255),
    pipeline_name       VARCHAR(500),
    pipeline_run_id     VARCHAR(500),
    triggered_by        VARCHAR(255),
    raw_json            JSONB,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(dora_analysis_id, external_id)
);

CREATE INDEX idx_deployments_analysis ON deployments(dora_analysis_id);
CREATE INDEX idx_deployments_env ON deployments(dora_analysis_id, environment);
CREATE INDEX idx_deployments_status ON deployments(dora_analysis_id, status);
CREATE INDEX idx_deployments_completed ON deployments(completed_at);
CREATE INDEX idx_deployments_commit ON deployments(commit_sha);

-- 5. Deployment Sync State
CREATE TABLE deployment_sync_states (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dora_analysis_id    UUID NOT NULL UNIQUE REFERENCES dora_analyses(id) ON DELETE CASCADE,
    last_sync_at        TIMESTAMPTZ,
    last_deployment_at  TIMESTAMPTZ,
    status              VARCHAR(30) NOT NULL DEFAULT 'IDLE',
    last_error          TEXT,
    last_sync_count     INTEGER DEFAULT 0
);

-- 6. DORA Metric Snapshots (pre-computed metrics per period)
CREATE TABLE dora_metric_snapshots (
    id                              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dora_analysis_id                UUID NOT NULL REFERENCES dora_analyses(id) ON DELETE CASCADE,
    period_start                    TIMESTAMPTZ NOT NULL,
    period_end                      TIMESTAMPTZ NOT NULL,
    -- Deployment Frequency
    deployment_count                INTEGER,
    deployment_frequency_per_day    DOUBLE PRECISION,
    df_level                        VARCHAR(20),
    -- Lead Time
    lead_time_median_minutes        DOUBLE PRECISION,
    lead_time_mean_minutes          DOUBLE PRECISION,
    lead_time_p90_minutes           DOUBLE PRECISION,
    lt_level                        VARCHAR(20),
    -- Change Failure Rate
    total_deployments_in_period     INTEGER,
    failed_deployments_in_period    INTEGER,
    change_failure_rate_percent     DOUBLE PRECISION,
    cfr_level                       VARCHAR(20),
    -- Recovery Time
    recovery_time_median_minutes    DOUBLE PRECISION,
    recovery_time_mean_minutes      DOUBLE PRECISION,
    fdrt_level                      VARCHAR(20),
    -- Overall
    overall_level                   VARCHAR(20),
    calculated_at                   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(dora_analysis_id, period_start, period_end)
);

CREATE INDEX idx_dora_snapshots_analysis ON dora_metric_snapshots(dora_analysis_id);
CREATE INDEX idx_dora_snapshots_period ON dora_metric_snapshots(period_start, period_end);
