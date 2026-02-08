package com.bemacro.bottleneck.infrastructure.adapter.persistence.adapter;

import com.bemacro.bottleneck.application.port.output.BottleneckRepository;
import com.bemacro.bottleneck.domain.valueobject.BottleneckResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * No-op implementation when no module provides BottleneckRepository.
 * Replace with a real implementation (e.g. in be-macro-git) to persist bottlenecks.
 */
@Slf4j
@Component
@ConditionalOnMissingBean(BottleneckRepository.class)
public class NoOpBottleneckRepository implements BottleneckRepository {

    @Override
    public void save(BottleneckResult result) {
        log.trace("NoOpBottleneckRepository: save ignored (no persistence configured)");
    }

    @Override
    public void saveAll(List<BottleneckResult> results) {
        log.trace("NoOpBottleneckRepository: saveAll ignored ({} results)", results != null ? results.size() : 0);
    }
}
