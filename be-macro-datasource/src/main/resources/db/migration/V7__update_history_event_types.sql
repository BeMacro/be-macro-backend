-- V7: Update event_type constraint to include new event types
ALTER TABLE datasource_history DROP CONSTRAINT IF EXISTS datasource_history_event_type_check;

ALTER TABLE datasource_history ADD CONSTRAINT datasource_history_event_type_check
    CHECK (event_type IN (
        'CONNECTION_TEST', 
        'COMMIT_SYNC', 
        'PR_SYNC', 
        'PULL_REQUEST_SYNC',
        'ANALYSIS_STARTED',
        'ANALYSIS_COMPLETED', 
        'ANALYSIS_FAILED',
        'SCHEDULER_TRIGGERED',
        'SCHEDULER_PAUSED',
        'SCHEDULER_RESUMED'
    ));
