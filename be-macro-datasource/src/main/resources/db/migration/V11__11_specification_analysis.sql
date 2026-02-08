-- Specification analysis and phase config (schema matches JPA entity: SpecificationAnalysis + embeddables)
CREATE TABLE IF NOT EXISTS specification_analysis (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    datasource_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    platform VARCHAR(50) NOT NULL,
    project_key VARCHAR(255),
    project_id VARCHAR(255),
    board_id VARCHAR(255),
    status VARCHAR(50) NOT NULL,
    last_sync_at TIMESTAMP,
    last_reanalysis_at TIMESTAMP,
    next_sync_at TIMESTAMP,
    last_error VARCHAR(2000),
    total_issues INTEGER,
    active_issues INTEGER,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    -- PolicyConfig embeddable
    grace_period_hours INTEGER,
    zombie_threshold_days INTEGER,
    ping_pong_threshold INTEGER,
    stale_threshold_days INTEGER,
    long_cycle_time_hours INTEGER,
    -- SchedulerConfig embeddable
    scheduler_enabled BOOLEAN,
    sync_interval_minutes INTEGER,
    initial_sync_days INTEGER,
    reanalysis_interval_hours INTEGER,
    -- DefectConfig embeddable (single column; lists/map in collection tables)
    severity_field_id VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS analysis_done_statuses (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id),
    status VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS analysis_ignored_statuses (
    analysis_id UUID NOT NULL REFERENCES specification_analysis(id),
    status VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS phase_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    color VARCHAR(255),
    phase_order INTEGER,
    analysis_id_reaction UUID REFERENCES specification_analysis(id),
    analysis_id_cycle UUID REFERENCES specification_analysis(id)
);

CREATE TABLE IF NOT EXISTS phase_config_active_statuses (
    phase_config_id UUID NOT NULL REFERENCES phase_config(id),
    status VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS phase_config_wait_statuses (
    phase_config_id UUID NOT NULL REFERENCES phase_config(id),
    status VARCHAR(255)
);

-- DefectConfig element collections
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
