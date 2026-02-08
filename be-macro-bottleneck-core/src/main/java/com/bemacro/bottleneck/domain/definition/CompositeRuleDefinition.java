package com.bemacro.bottleneck.domain.definition;

import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

import java.util.List;

/**
 * Definition for a composite rule built from conditions.
 */
@Value
@Builder
public class CompositeRuleDefinition {
    @NonNull
    String name;

    String description;

    @NonNull
    String domain;

    @NonNull
    Severity severity;

    @NonNull
    LogicOperator rootLogic;

    @Builder.Default
    List<ConditionGroupDefinition> conditionGroups = List.of();

    @Builder.Default
    boolean enabled = true;

    @Builder.Default
    boolean allowOverride = true;

    String createdBy;
}
