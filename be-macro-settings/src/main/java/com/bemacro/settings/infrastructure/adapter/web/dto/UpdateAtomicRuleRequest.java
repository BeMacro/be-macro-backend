package com.bemacro.settings.infrastructure.adapter.web.dto;

import lombok.Data;

@Data
public class UpdateAtomicRuleRequest {
    private Double defaultValue;
    private Double warningThreshold;
    private Double criticalThreshold;
    private Boolean enabledByDefault;
    private String defaultSeverity;
}
