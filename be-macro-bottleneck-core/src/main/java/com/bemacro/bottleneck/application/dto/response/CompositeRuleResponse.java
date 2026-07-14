package com.bemacro.bottleneck.application.dto.response;

import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.domain.entity.ConditionGroup;
import com.bemacro.bottleneck.domain.entity.RuleCondition;
import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.bottleneck.domain.valueobject.Severity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CompositeRuleResponse(
    UUID id,
    String name,
    String description,
    Severity severity,
    LogicOperator rootLogic,
    List<ConditionGroupDto> conditionGroups,
    boolean enabled,
    boolean allowOverride,
    Instant createdAt,
    String createdBy
) {
    public record ConditionGroupDto(
        UUID id,
        LogicOperator logic,
        boolean negated,
        List<ConditionDto> conditions,
        List<ConditionGroupDto> nestedGroups
    ) {}

    public record ConditionDto(
        UUID id,
        String metricType,
        Operator operator,
        Double value
    ) {}

    public static CompositeRuleResponse from(CompositeRule rule) {
        return new CompositeRuleResponse(
            rule.getId(),
            rule.getName(),
            rule.getDescription(),
            rule.getSeverity(),
            rule.getRootLogic(),
            rule.getConditionGroups().stream()
                    .map(CompositeRuleResponse::mapGroup)
                    .toList(),
            rule.isEnabled(),
            rule.isAllowOverride(),
            rule.getCreatedAt(),
            rule.getCreatedBy()
        );
    }

    private static ConditionGroupDto mapGroup(ConditionGroup group) {
        return new ConditionGroupDto(
            group.getId(),
            group.getLogic(),
            group.isNegated(),
            group.getConditions().stream()
                    .map(c -> new ConditionDto(
                            c.getId(),
                            c.getMetricType(),
                            c.getOperator(),
                            c.getValue()
                    ))
                    .toList(),
            group.getNestedGroups().stream()
                    .map(CompositeRuleResponse::mapGroup)
                    .toList()
        );
    }
}
