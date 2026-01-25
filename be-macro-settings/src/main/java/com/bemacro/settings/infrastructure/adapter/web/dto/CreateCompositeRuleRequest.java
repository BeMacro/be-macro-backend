package com.bemacro.settings.infrastructure.adapter.web.dto;

import com.bemacro.settings.domain.entity.CompositeRule;
import com.bemacro.settings.domain.entity.ConditionGroup;
import com.bemacro.settings.domain.entity.RuleCondition;
import com.bemacro.settings.domain.valueobject.LogicOperator;
import com.bemacro.settings.domain.valueobject.MetricType;
import com.bemacro.settings.domain.valueobject.Operator;
import com.bemacro.settings.domain.valueobject.Severity;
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
    
    @NotNull
    private Severity severity;
    
    @NotNull
    private LogicOperator rootLogic;
    
    @NotEmpty
    @Valid
    private List<ConditionGroupRequest> conditionGroups;
    
    private boolean enabled = true;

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
        private MetricType metricType;
        
        @NotNull
        private Operator operator;
        
        @NotNull
        private Double value;
    }

    public CompositeRule toEntity(String createdBy) {
        CompositeRule rule = CompositeRule.builder()
                .name(name)
                .description(description)
                .severity(severity)
                .rootLogic(rootLogic)
                .enabled(enabled)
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
