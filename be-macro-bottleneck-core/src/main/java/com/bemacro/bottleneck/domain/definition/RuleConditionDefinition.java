package com.bemacro.bottleneck.domain.definition;

import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

/**
 * Definition for a single condition inside a composite rule.
 */
@Value
@Builder
public class RuleConditionDefinition {
    @NonNull
    String metricType;

    @NonNull
    Operator operator;

    @NonNull
    Double value;

    public static RuleConditionDefinition fromAtomicRule(AtomicRuleDefinition rule) {
        Assert.requireState(rule.getDefaultOperator() != null && rule.getDefaultValue() != null,
                ErrorCode.BAD_REQUEST, "error.atomicRuleOperatorAndValueRequired");
        return RuleConditionDefinition.builder()
                .metricType(rule.getMetricType())
                .operator(rule.getDefaultOperator())
                .value(rule.getDefaultValue())
                .build();
    }
}
