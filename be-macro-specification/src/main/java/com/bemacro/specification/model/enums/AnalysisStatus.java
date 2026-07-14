package com.bemacro.specification.model.enums;

/**
 * Status of a Specification Analysis.
 */
public enum AnalysisStatus {
    PENDING,    // Created but not yet synced
    IDLE,       // Waiting for next sync
    RUNNING,    // Currently syncing
    FINISHED,   // Sync completed successfully
    FAILED,     // Sync failed
    PAUSED,     // Manually paused by user
    DISABLED    // Disabled
}
