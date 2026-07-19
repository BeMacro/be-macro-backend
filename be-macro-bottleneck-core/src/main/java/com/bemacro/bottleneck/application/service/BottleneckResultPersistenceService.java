package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.output.BottleneckResultPersistencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import org.apache.commons.collections4.CollectionUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service for saving and loading bottleneck detection results (standard format).
 * Uses the persistence port; implementing module (e.g. git) persists to its own DB.
 * No table or entity in core.
 */
@Service
@RequiredArgsConstructor
public class BottleneckResultPersistenceService {

    private final BottleneckResultPersistencePort persistencePort;

    /**
     * Saves detection results for the given context and date range.
     * Replaces any existing results for the same context and range.
     */
    public void saveResults(UUID contextId, Instant rangeStart, Instant rangeEnd, List<BottleneckResultDto> results) {
        if (CollectionUtils.isEmpty(results)) {
            return;
        }
        persistencePort.deleteByContextAndDateRange(contextId, rangeStart, rangeEnd);
        persistencePort.save(contextId, rangeStart, rangeEnd, results);
    }

    /**
     * Loads persisted results for the given context and date range.
     */
    public List<BottleneckResultDto> getResults(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        return persistencePort.findByContextAndDateRange(contextId, rangeStart, rangeEnd);
    }
}
