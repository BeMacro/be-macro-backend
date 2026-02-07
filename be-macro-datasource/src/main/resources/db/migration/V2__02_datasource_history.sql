-- Datasource history and audit
CREATE TABLE IF NOT EXISTS datasource_history (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    last_modified_at TIMESTAMP NOT NULL,
    version BIGINT,
    datasource_id UUID NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL,
    message VARCHAR(500),
    endpoint VARCHAR(255),
    duration_ms BIGINT,
    occurred_at TIMESTAMP NOT NULL,
    trigger_user VARCHAR(100),
    error_details TEXT,
    CONSTRAINT fk_history_datasource FOREIGN KEY (datasource_id) REFERENCES datasources(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_history_datasource_id ON datasource_history(datasource_id);
CREATE INDEX IF NOT EXISTS idx_history_occurred_at ON datasource_history(occurred_at);
CREATE INDEX IF NOT EXISTS idx_history_event_type ON datasource_history(event_type);
CREATE INDEX IF NOT EXISTS idx_history_status ON datasource_history(status);

ALTER TABLE datasource_history ADD CONSTRAINT datasource_history_event_type_check
    CHECK (event_type IN (
        'CONNECTION_TEST', 'COMMIT_SYNC', 'PR_SYNC', 'PULL_REQUEST_SYNC',
        'ANALYSIS_STARTED', 'ANALYSIS_COMPLETED', 'ANALYSIS_FAILED',
        'SCHEDULER_TRIGGERED', 'SCHEDULER_PAUSED', 'SCHEDULER_RESUMED'
    ));
