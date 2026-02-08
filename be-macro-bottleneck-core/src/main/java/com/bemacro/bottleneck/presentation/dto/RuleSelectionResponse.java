package com.bemacro.bottleneck.presentation.dto;

import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.domain.valueobject.RuleType;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class RuleSelectionResponse {
    private UUID id;
    private String scopeType;
    private UUID scopeId;
    private UUID ruleId;
    private RuleType ruleType;
    private boolean enabled;
    private Double thresholdOverride;
    private Double warningOverride;
    private Double criticalOverride;

    public static RuleSelectionResponse from(RuleSelection selection) {
        return RuleSelectionResponse.builder()
                .id(selection.getId())
                .scopeType(selection.getScopeType())
                .scopeId(selection.getScopeId())
                .ruleId(selection.getRuleId())
                .ruleType(selection.getRuleType())
                .enabled(selection.isEnabled())
                .thresholdOverride(selection.getThresholdOverride())
                .warningOverride(selection.getWarningOverride())
                .criticalOverride(selection.getCriticalOverride())
                .build();
    }
}
