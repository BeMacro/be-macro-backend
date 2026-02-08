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
}
