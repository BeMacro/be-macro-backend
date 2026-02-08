package com.bemacro.bottleneck.domain.definition;

import com.bemacro.bottleneck.domain.valueobject.Operator;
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
        if (rule.getDefaultOperator() == null || rule.getDefaultValue() == null) {
            throw new IllegalArgumentException("Atomic rule must define operator and default value");
        }
        return RuleConditionDefinition.builder()
                .metricType(rule.getMetricType())
                .operator(rule.getDefaultOperator())
                .value(rule.getDefaultValue())
                .build();
    }
}
