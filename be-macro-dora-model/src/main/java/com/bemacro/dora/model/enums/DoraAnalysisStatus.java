package com.bemacro.dora.model.enums;

/**
 * Status of a DORA Analysis.
 */
public enum DoraAnalysisStatus {
    PENDING,    // Created but not yet synced
    IDLE,       // Waiting for next sync
    RUNNING,    // Currently syncing
    FINISHED,   // Sync completed successfully
    FAILED,     // Sync failed
    PAUSED,     // Manually paused by user
    DISABLED    // Disabled
}
