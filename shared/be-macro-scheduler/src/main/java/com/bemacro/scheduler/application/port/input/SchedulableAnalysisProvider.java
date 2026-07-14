package com.bemacro.scheduler.application.port.input;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port for a module that has "analyses" that can be run on a schedule
 * (e.g. Development Analysis, Specification Analysis, DORA Analysis).
 *
 * Implement this interface and register as a Spring bean; the shared
 * {@link com.bemacro.scheduler.application.service.AnalysisSchedulerRunner} will
 * periodically call {@link #findReadyForSync(Instant)} and
 * {@link #triggerSync(UUID)} for each due analysis.
 *
 * @author Omer Karabas
 */
public interface SchedulableAnalysisProvider {

    /**
     * Identifier for this provider (e.g. "DEVELOPMENT", "SPECIFICATION", "DORA").
     * Used for logging and metrics.
     */
    String getType();

    /**
     * Returns analysis IDs that are due for sync (scheduler enabled,
     * next run time passed, not running/paused).
     */
    List<UUID> findReadyForSync(Instant now);

    /**
     * Triggers sync for the given analysis. Implementation should run
     * asynchronously or in a separate transaction if long-running.
     */
    void triggerSync(UUID analysisId);

    /**
     * Optional: returns analysis IDs due for reanalysis (e.g. metrics recalculation).
     * Default: empty list.
     */
    default List<UUID> findReadyForReanalysis(Instant threshold) {
        return List.of();
    }

    /**
     * Optional: triggers reanalysis for the given analysis.
     * Default: no-op.
     */
    default void triggerReanalysis(UUID analysisId) {
        // no-op
    }

    /**
     * Returns analysis IDs that have been stuck in RUNNING state for too long.
     * These should be reset to allow the scheduler to pick them up again.
     *
     * @param staleThreshold analyses running since before this instant are considered stale
     * @return list of stale analysis IDs
     */
    default List<UUID> findStaleRunning(Instant staleThreshold) {
        return List.of();
    }

    /**
     * Resets a stale RUNNING analysis back to ACTIVE state.
     * Called when an analysis has been stuck in RUNNING for too long.
     *
     * @param analysisId the analysis to reset
     */
    default void resetStaleRunning(UUID analysisId) {
        // no-op
    }

    /**
     * Resets all RUNNING analyses to ACTIVE state.
     * Called during graceful shutdown to prevent analyses from being stuck.
     *
     * @return number of analyses reset
     */
    default int resetAllRunningOnShutdown() {
        return 0;
    }
}
