-- Drop existing check constraint if it exists
ALTER TABLE datasource_history DROP CONSTRAINT IF EXISTS datasource_history_event_type_check;

-- Add new check constraint with all valid event types
ALTER TABLE datasource_history 
    ADD CONSTRAINT datasource_history_event_type_check 
    CHECK (event_type IN ('CONNECTION_TEST', 'COMMIT_SYNC', 'PULL_REQUEST_SYNC'));
