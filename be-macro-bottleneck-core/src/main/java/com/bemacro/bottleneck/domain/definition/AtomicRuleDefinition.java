package com.bemacro.bottleneck.domain.definition;

import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

/**
 * Definition for a single atomic rule.
 */
@Value
@Builder
public class AtomicRuleDefinition {
    @NonNull
    String code;

    @NonNull
    String name;

    String description;

    /** Optional; if null or blank, provider.domain() is used during sync. */
    String domain;

    @NonNull
    String metricType;

    @NonNull
    Operator defaultOperator;

    @NonNull
    Double defaultValue;

    Double warningThreshold;

    Double criticalThreshold;

    Severity defaultSeverity;

    @Builder.Default
    boolean systemDefined = true;

    @Builder.Default
    boolean enabledByDefault = true;

    @Builder.Default
    boolean allowOverride = true;
}
