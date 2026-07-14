package com.bemacro.bottleneck.application.dto.response;

import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.bottleneck.domain.valueobject.Severity;

import java.util.UUID;

public record AtomicRuleResponse(
    UUID id,
    String code,
    String name,
    String description,
    String metricType,
    Operator defaultOperator,
    Double defaultValue,
    Double warningThreshold,
    Double criticalThreshold,
    Severity defaultSeverity,
    boolean systemDefined,
    boolean enabledByDefault,
    boolean allowOverride
) {
    public static AtomicRuleResponse from(AtomicRule rule) {
        return new AtomicRuleResponse(
            rule.getId(),
            rule.getCode(),
            rule.getName(),
            rule.getDescription(),
            rule.getMetricType(),
            rule.getDefaultOperator(),
            rule.getDefaultValue(),
            rule.getWarningThreshold(),
            rule.getCriticalThreshold(),
            rule.getDefaultSeverity(),
            rule.isSystemDefined(),
            rule.isEnabledByDefault(),
            rule.isAllowOverride()
        );
    }
}
