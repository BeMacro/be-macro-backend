package com.bemacro.bottleneck.presentation.dto;

import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.domain.entity.ConditionGroup;
import com.bemacro.bottleneck.domain.entity.RuleCondition;
import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CreateCompositeRuleRequest {

    @NotBlank
    private String name;

    private String description;

    @NotBlank
    private String domain;

    @NotNull
    private Severity severity;

    @NotNull
    private LogicOperator rootLogic;

    @NotEmpty
    @Valid
    private List<ConditionGroupRequest> conditionGroups;

    private boolean enabled = true;
    private boolean allowOverride = true;

    @Data
    public static class ConditionGroupRequest {
        @NotNull
        private LogicOperator logic;

        private boolean negated = false;

        @Valid
        private List<ConditionRequest> conditions;

        @Valid
        private List<ConditionGroupRequest> nestedGroups;
    }

    @Data
    public static class ConditionRequest {
        @NotNull
        private String metricType;

        @NotNull
        private Operator operator;

        @NotNull
        private Double value;
    }

    public CompositeRule toEntity(String createdBy) {
        CompositeRule rule = CompositeRule.builder()
                .name(name)
                .description(description)
                .domain(domain)
                .severity(severity)
                .rootLogic(rootLogic)
                .enabled(enabled)
                .allowOverride(allowOverride)
                .createdBy(createdBy)
                .build();

        if (conditionGroups != null) {
            for (ConditionGroupRequest groupRequest : conditionGroups) {
                rule.addConditionGroup(mapGroup(groupRequest));
            }
        }

        return rule;
    }

    private ConditionGroup mapGroup(ConditionGroupRequest request) {
        ConditionGroup group = ConditionGroup.builder()
                .logic(request.getLogic())
                .negated(request.isNegated())
                .build();

        if (request.getConditions() != null) {
            for (ConditionRequest condRequest : request.getConditions()) {
                group.addCondition(RuleCondition.builder()
                        .metricType(condRequest.getMetricType())
                        .operator(condRequest.getOperator())
                        .value(condRequest.getValue())
                        .build());
            }
        }

        if (request.getNestedGroups() != null) {
            for (ConditionGroupRequest nestedRequest : request.getNestedGroups()) {
                group.addNestedGroup(mapGroup(nestedRequest));
            }
        }

        return group;
    }
}
