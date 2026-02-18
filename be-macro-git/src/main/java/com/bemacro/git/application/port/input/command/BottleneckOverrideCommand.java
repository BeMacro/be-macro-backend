package com.bemacro.git.application.port.input.command;

import lombok.Builder;

/**
 * Command for overriding bottleneck rules in development analysis.
 */
@Builder
public record BottleneckOverrideCommand(
        String ruleCode,
        Boolean enabled,
        Double threshold,
        Double warningThreshold,
        Double criticalThreshold) {
}
