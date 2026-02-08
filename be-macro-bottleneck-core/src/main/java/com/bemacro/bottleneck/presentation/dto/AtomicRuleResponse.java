package com.bemacro.bottleneck.presentation.dto;

import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class AtomicRuleResponse {
    private UUID id;
    private String code;
    private String name;
    private String description;
    private String domain;
    private String metricType;
    private Operator defaultOperator;
    private Double defaultValue;
    private Double warningThreshold;
    private Double criticalThreshold;
    private Severity defaultSeverity;
    private boolean systemDefined;
    private boolean enabledByDefault;
    private boolean allowOverride;

    public static AtomicRuleResponse from(AtomicRule rule) {
        return AtomicRuleResponse.builder()
                .id(rule.getId())
                .code(rule.getCode())
                .name(rule.getName())
                .description(rule.getDescription())
                .domain(rule.getDomain())
                .metricType(rule.getMetricType())
                .defaultOperator(rule.getDefaultOperator())
                .defaultValue(rule.getDefaultValue())
                .warningThreshold(rule.getWarningThreshold())
                .criticalThreshold(rule.getCriticalThreshold())
                .defaultSeverity(rule.getDefaultSeverity())
                .systemDefined(rule.isSystemDefined())
                .enabledByDefault(rule.isEnabledByDefault())
                .allowOverride(rule.isAllowOverride())
                .build();
    }
}
