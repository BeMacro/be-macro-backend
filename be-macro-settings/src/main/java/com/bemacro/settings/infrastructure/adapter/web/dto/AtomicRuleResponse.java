package com.bemacro.settings.infrastructure.adapter.web.dto;

import com.bemacro.settings.domain.entity.AtomicRule;
import com.bemacro.settings.domain.valueobject.MetricType;
import com.bemacro.settings.domain.valueobject.Operator;
import com.bemacro.settings.domain.valueobject.Severity;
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
    private MetricType metricType;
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
