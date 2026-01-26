package com.bemacro.settings.application.dto;

import lombok.Builder;

/**
 * DTO for applying rule overrides to an analysis.
 */
@Builder
public record RuleOverrideConfig(
    String ruleCode,
    Boolean enabled,
    Double threshold,
    Double warningThreshold,
    Double criticalThreshold
) {}
