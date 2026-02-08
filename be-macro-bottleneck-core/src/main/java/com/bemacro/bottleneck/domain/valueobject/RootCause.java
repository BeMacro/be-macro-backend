package com.bemacro.bottleneck.domain.valueobject;

import lombok.Builder;
import lombok.Value;

/**
 * Root cause of a bottleneck: which rule fired, what value, what threshold.
 */
@Value
@Builder
public class RootCause {
    String ruleCode;
    String metricType;
    Double actualValue;
    Double threshold;
    String message;
}
