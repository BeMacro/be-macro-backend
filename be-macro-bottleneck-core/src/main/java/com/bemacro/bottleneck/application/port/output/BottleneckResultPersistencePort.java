package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port for persisting and reading bottleneck detection results in the standard format.
 * Implementing module (e.g. git) persists to its own DB with format-compliant entities.
 * Core calls this port; it does not implement persistence itself.
 */
public interface BottleneckResultPersistencePort {

    /**
     * Save detection results for a context and date range.
     * Replaces any existing results for the same context and range (caller may delete first if needed).
     */
    void save(UUID contextId, Instant rangeStart, Instant rangeEnd, List<BottleneckResultDto> results);

    /**
     * Find persisted results for the given context and date range.
     */
    List<BottleneckResultDto> findByContextAndDateRange(UUID contextId, Instant rangeStart, Instant rangeEnd);

    /**
     * Delete existing results for the given context and date range (for idempotent replace).
     */
    void deleteByContextAndDateRange(UUID contextId, Instant rangeStart, Instant rangeEnd);
}
