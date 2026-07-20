package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.input.BottleneckEvaluationPort;
import com.bemacro.bottleneck.application.port.output.BottleneckResultPersistencePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.apache.commons.collections4.CollectionUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates "run detection": call evaluation port (module runs detection), then persist via persistence port.
 * Controller and triggering flow use this; no detection logic in core.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BottleneckDetectionOrchestrationService {

    private final BottleneckEvaluationPort evaluationPort;
    private final BottleneckResultPersistencePort persistencePort;

    /**
     * Run detection for the given context and date range: evaluate (module) then save (module via port).
     * JPA delete/save işlemleri için transaction zorunludur.
     *
     * REQUIRES_NEW: callers (post-sync/reanalysis flows) treat detection as a
     * best-effort step and catch its failures — with the default REQUIRED
     * propagation, an exception here would mark the caller's own transaction
     * rollback-only even though the caller believes it "handled" the failure.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void runDetection(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        log.info("Running bottleneck detection for context {} range {} to {}", contextId, rangeStart, rangeEnd);
        List<BottleneckResultDto> results = evaluationPort.evaluate(contextId, rangeStart, rangeEnd);
        if (CollectionUtils.isNotEmpty(results)) {
            persistencePort.deleteByContextAndDateRange(contextId, rangeStart, rangeEnd);
            persistencePort.save(contextId, rangeStart, rangeEnd, results);
            log.info("Persisted {} bottleneck results for context {}", results.size(), contextId);
        }
    }
}
