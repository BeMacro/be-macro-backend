package com.bemacro.bottleneck.presentation.dto;

import com.bemacro.bottleneck.domain.valueobject.RuleOverride;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
public class RuleOverrideResponse {
    private String ruleCode;
    private Boolean enabled;
    private Double threshold;
    private Double warningThreshold;
    private Double criticalThreshold;

    public static RuleOverrideResponse from(RuleOverride o) {
        return RuleOverrideResponse.builder()
                .ruleCode(o.getRuleCode())
                .enabled(o.getEnabled())
                .threshold(o.getThreshold())
                .warningThreshold(o.getWarningThreshold())
                .criticalThreshold(o.getCriticalThreshold())
                .build();
    }

    public static List<RuleOverrideResponse> fromList(List<RuleOverride> list) {
        return list == null ? List.of() : list.stream().map(RuleOverrideResponse::from).collect(Collectors.toList());
    }
}
