package com.bemacro.bottleneck.application.dto.request;

import lombok.Data;

@Data
public class UpdateAtomicRuleRequest {
    private Double defaultValue;
    private Double warningThreshold;
    private Double criticalThreshold;
    private Boolean enabledByDefault;
    private Boolean allowOverride;
    private String defaultSeverity;
}
