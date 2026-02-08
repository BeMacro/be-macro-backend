package com.bemacro.bottleneck.domain.definition;

import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

import java.util.List;

/**
 * Definition for a group of conditions combined by a logic operator.
 */
@Value
@Builder
public class ConditionGroupDefinition {
    @NonNull
    LogicOperator logic;

    @Builder.Default
    boolean negated = false;

    @Builder.Default
    List<RuleConditionDefinition> conditions = List.of();

    @Builder.Default
    List<ConditionGroupDefinition> nestedGroups = List.of();
}
