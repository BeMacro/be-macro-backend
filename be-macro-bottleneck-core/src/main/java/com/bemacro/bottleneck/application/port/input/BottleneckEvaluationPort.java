package com.bemacro.bottleneck.application.port.input;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port for running bottleneck evaluation for a context and date range.
 * Implementing module (e.g. git) runs its domain detection and returns results in standard format.
 * Core uses this to orchestrate "run detection" then persist via BottleneckResultPersistencePort.
 */
public interface BottleneckEvaluationPort {

    /**
     * Evaluate (run detection) for the given context and date range.
     * Returns results in standard format; core will pass these to persistence port.
     */
    List<BottleneckResultDto> evaluate(UUID contextId, Instant rangeStart, Instant rangeEnd);
}
