package com.bemacro.bottleneck.infrastructure.adapter.persistence.adapter;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.output.BottleneckResultPersistencePort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@ConditionalOnMissingBean(BottleneckResultPersistencePort.class)
public class NoOpBottleneckResultPersistencePort implements BottleneckResultPersistencePort {

    @Override
    public void save(UUID contextId, Instant rangeStart, Instant rangeEnd, List<BottleneckResultDto> results) {
        log.trace("NoOp: save ignored ({} results for context {})", results != null ? results.size() : 0, contextId);
    }

    @Override
    public List<BottleneckResultDto> findByContextAndDateRange(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        log.trace("NoOp: findByContextAndDateRange returns empty for context {}", contextId);
        return Collections.emptyList();
    }

    @Override
    public void deleteByContextAndDateRange(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        log.trace("NoOp: deleteByContextAndDateRange ignored for context {}", contextId);
    }
}
