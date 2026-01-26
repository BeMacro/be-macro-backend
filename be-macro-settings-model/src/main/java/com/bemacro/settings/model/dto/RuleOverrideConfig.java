package com.bemacro.settings.model.dto;

import lombok.Builder;

/**
 * DTO for applying rule overrides.
 */
@Builder
public record RuleOverrideConfig(
    String ruleCode,
    Boolean enabled,
    Double threshold,
    Double warningThreshold,
    Double criticalThreshold
) {}
