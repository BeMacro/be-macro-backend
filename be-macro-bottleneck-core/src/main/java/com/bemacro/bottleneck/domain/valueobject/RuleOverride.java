package com.bemacro.bottleneck.domain.valueobject;

import lombok.Builder;
import lombok.Value;

/**
 * Per-analysis override for a single rule (enabled + thresholds).
 */
@Value
@Builder
public class RuleOverride {
    String ruleCode;
    Boolean enabled;
    Double threshold;
    Double warningThreshold;
    Double criticalThreshold;
}
