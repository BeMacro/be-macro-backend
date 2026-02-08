package com.bemacro.bottleneck.presentation.dto;

import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.domain.entity.ConditionGroup;
import com.bemacro.bottleneck.domain.entity.RuleCondition;
import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class CompositeRuleResponse {
    private UUID id;
    private String name;
    private String description;
    private String domain;
    private Severity severity;
    private LogicOperator rootLogic;
    private List<ConditionGroupDto> conditionGroups;
    private boolean enabled;
    private boolean allowOverride;
    private Instant createdAt;
    private String createdBy;

    @Data
    @Builder
    public static class ConditionGroupDto {
        private UUID id;
        private LogicOperator logic;
        private boolean negated;
        private List<ConditionDto> conditions;
        private List<ConditionGroupDto> nestedGroups;
    }

    @Data
    @Builder
    public static class ConditionDto {
        private UUID id;
        private String metricType;
        private Operator operator;
        private Double value;
    }

    public static CompositeRuleResponse from(CompositeRule rule) {
        return CompositeRuleResponse.builder()
                .id(rule.getId())
                .name(rule.getName())
                .description(rule.getDescription())
                .domain(rule.getDomain())
                .severity(rule.getSeverity())
                .rootLogic(rule.getRootLogic())
                .conditionGroups(rule.getConditionGroups().stream()
                        .map(CompositeRuleResponse::mapGroup)
                        .toList())
                .enabled(rule.isEnabled())
                .allowOverride(rule.isAllowOverride())
                .createdAt(rule.getCreatedAt())
                .createdBy(rule.getCreatedBy())
                .build();
    }

    private static ConditionGroupDto mapGroup(ConditionGroup group) {
        return ConditionGroupDto.builder()
                .id(group.getId())
                .logic(group.getLogic())
                .negated(group.isNegated())
                .conditions(group.getConditions().stream()
                        .map(c -> ConditionDto.builder()
                                .id(c.getId())
                                .metricType(c.getMetricType())
                                .operator(c.getOperator())
                                .value(c.getValue())
                                .build())
                        .toList())
                .nestedGroups(group.getNestedGroups().stream()
                        .map(CompositeRuleResponse::mapGroup)
                        .toList())
                .build();
    }
}
