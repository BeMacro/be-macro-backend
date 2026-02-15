package com.bemacro.git.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.input.BottleneckEvaluationPort;
import com.bemacro.bottleneck.application.service.GenericBottleneckDetectionEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Git module's implementation of core's BottleneckEvaluationPort.
 *
 * Now delegates to GenericBottleneckDetectionEngine which uses GitBottleneckMetricAdapter
 * for domain-specific evaluation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BottleneckEvaluationPortAdapter implements BottleneckEvaluationPort {

    private final GenericBottleneckDetectionEngine detectionEngine;

    private static final String CONTEXT_TYPE = "DEVELOPMENT";

    @Override
    public List<BottleneckResultDto> evaluate(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        log.info("Evaluating bottlenecks for context {} using GenericBottleneckDetectionEngine", contextId);
        return detectionEngine.runDetection(contextId, CONTEXT_TYPE, rangeStart, rangeEnd);
    }
}
