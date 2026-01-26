package com.bemacro.settings.shared.dto;

import lombok.Builder;

/**
 * Shared DTO for applying rule overrides.
 * Used for transferring override configuration between modules.
 */
@Builder
public record RuleOverrideConfig(
    String ruleCode,
    Boolean enabled,
    Double threshold,
    Double warningThreshold,
    Double criticalThreshold
) {}
