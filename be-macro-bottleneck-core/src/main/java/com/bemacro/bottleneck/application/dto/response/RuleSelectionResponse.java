package com.bemacro.bottleneck.application.dto.response;

import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.domain.valueobject.RuleType;

import java.util.UUID;

public record RuleSelectionResponse(
    UUID id,
    String scopeType,
    UUID scopeId,
    UUID ruleId,
    RuleType ruleType,
    boolean enabled,
    Double thresholdOverride,
    Double warningOverride,
    Double criticalOverride
) {
    public static RuleSelectionResponse from(RuleSelection selection) {
        return new RuleSelectionResponse(
            selection.getId(),
            selection.getScopeType(),
            selection.getScopeId(),
            selection.getRuleId(),
            selection.getRuleType(),
            selection.isEnabled(),
            selection.getThresholdOverride(),
            selection.getWarningOverride(),
            selection.getCriticalOverride()
        );
    }
}
