package com.bemacro.bottleneck.infrastructure.adapter;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.input.BottleneckEvaluationPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@ConditionalOnMissingBean(BottleneckEvaluationPort.class)
public class NoOpBottleneckEvaluationPort implements BottleneckEvaluationPort {

    @Override
    public List<BottleneckResultDto> evaluate(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        log.trace("NoOp: evaluate returns empty for context {}", contextId);
        return Collections.emptyList();
    }
}
