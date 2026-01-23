package com.bemacro.git.domain.valueobject.constants;

/**
 * Status of a CodingAnalysis.
 *
 * @author Omer Karabas
 */
public enum AnalysisStatus {

    /**
     * Analysis created, awaiting initial sync.
     */
    PENDING,

    /**
     * Waiting for next scheduled sync.
     */
    IDLE,

    /**
     * Currently running (fetching/analyzing).
     */
    RUNNING,

    /**
     * Last sync completed successfully (finished).
     */
    FINISHED,

    /**
     * Last sync failed.
     */
    FAILED,

    /**
     * Scheduler paused by user.
     */
    PAUSED,

    /**
     * Analysis disabled/archived.
     */
    DISABLED
}
