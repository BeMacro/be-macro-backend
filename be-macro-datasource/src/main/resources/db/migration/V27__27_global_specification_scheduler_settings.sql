-- Global Specification Scheduler Settings Table
-- Stores scheduler configuration for Specification Analysis module

CREATE TABLE global_specification_scheduler_settings (
    id UUID PRIMARY KEY,
    scheduler_enabled BOOLEAN NOT NULL DEFAULT true,
    sync_interval_minutes INTEGER NOT NULL DEFAULT 30,
    reanalysis_interval_hours INTEGER NOT NULL DEFAULT 24,
    initial_sync_days INTEGER NOT NULL DEFAULT 365,
    inactive_threshold_days INTEGER,
    max_retries INTEGER,
    retry_delay_ms BIGINT,
    run_interval_minutes INTEGER DEFAULT 5,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    updated_by VARCHAR(255)
);

-- Insert default settings
INSERT INTO global_specification_scheduler_settings (
    id, scheduler_enabled, sync_interval_minutes, reanalysis_interval_hours,
    initial_sync_days, inactive_threshold_days, max_retries, retry_delay_ms,
    run_interval_minutes, created_at
) VALUES (
    'c0000001-0000-0000-0000-000000000001'::UUID,
    true,
    30,
    24,
    365,
    30,
    3,
    60000,
    5,
    CURRENT_TIMESTAMP
);
