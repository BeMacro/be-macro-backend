package com.bemacro.bottleneck.domain.valueobject;

import lombok.Builder;
import lombok.Value;

import java.util.UUID;

/**
 * Result of bottleneck detection: one violated rule with root cause.
 */
@Value
@Builder
public class BottleneckResult {
    UUID ruleId;
    String ruleCode;
    String ruleName;
    Severity severity;
    Double actualValue;
    Double threshold;
    RootCause rootCause;
}
