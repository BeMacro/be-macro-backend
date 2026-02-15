package com.bemacro.bottleneck.infrastructure.adapter;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.RuleEvaluationResult;
import com.bemacro.bottleneck.application.port.input.BottleneckMetricPort;
import com.bemacro.bottleneck.domain.entity.AtomicRule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * No-op implementation of BottleneckMetricPort.
 * Used as fallback when no module provides a concrete implementation.
 * Only active if no other BottleneckMetricPort beans exist.
 */
@Component
@ConditionalOnMissingBean(value = BottleneckMetricPort.class, ignored = NoOpBottleneckMetricPort.class)
public class NoOpBottleneckMetricPort implements BottleneckMetricPort {

    @Override
    public String getContextType() {
        return "NONE";
    }

    @Override
    public Set<String> getSupportedRuleCodes() {
        return Set.of();
    }

    @Override
    public RuleEvaluationResult evaluateRule(UUID contextId, AtomicRule rule, Instant rangeStart, Instant rangeEnd) {
        return RuleEvaluationResult.noBottleneck();
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID contextId, String ruleCode, Instant rangeStart, Instant rangeEnd) {
        return List.of();
    }
}
