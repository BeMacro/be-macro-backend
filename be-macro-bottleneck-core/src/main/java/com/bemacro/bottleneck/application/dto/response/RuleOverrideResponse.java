package com.bemacro.bottleneck.application.dto.response;

import com.bemacro.bottleneck.domain.valueobject.RuleOverride;

import java.util.List;

public record RuleOverrideResponse(
    String ruleCode,
    Boolean enabled,
    Double threshold,
    Double warningThreshold,
    Double criticalThreshold
) {
    public static RuleOverrideResponse from(RuleOverride o) {
        return new RuleOverrideResponse(
            o.getRuleCode(),
            o.getEnabled(),
            o.getThreshold(),
            o.getWarningThreshold(),
            o.getCriticalThreshold()
        );
    }

    public static List<RuleOverrideResponse> fromList(List<RuleOverride> list) {
        return list == null ? List.of() : list.stream().map(RuleOverrideResponse::from).toList();
    }
}
