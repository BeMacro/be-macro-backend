package com.bemacro.git.presentation.dto;

import lombok.Builder;

/**
 * DTO for overriding bottleneck rules in development analysis requests.
 */
@Builder
public record BottleneckRuleOverride(
    String ruleCode,
    Boolean enabled,
    Double threshold,
    Double warningThreshold,
    Double criticalThreshold
) {}
