package com.bemacro.messaging.event;

/**
 * Types of history events that can be recorded for datasources.
 */
public enum HistoryEventType {
    // Connection events
    CONNECTION_TEST,
    
    // Data sync events
    COMMIT_SYNC,
    PR_SYNC,
    PULL_REQUEST_SYNC, // Alias for PR_SYNC
    
    // Analysis events
    ANALYSIS_STARTED,
    ANALYSIS_COMPLETED,
    ANALYSIS_FAILED,
    
    // Scheduler events
    SCHEDULER_TRIGGERED,
    SCHEDULER_PAUSED,
    SCHEDULER_RESUMED
}
