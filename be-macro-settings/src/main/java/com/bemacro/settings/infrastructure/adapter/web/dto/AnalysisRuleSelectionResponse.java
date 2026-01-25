package com.bemacro.settings.infrastructure.adapter.web.dto;

import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.valueobject.RuleType;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class AnalysisRuleSelectionResponse {
    private UUID id;
    private UUID analysisId;
    private UUID ruleId;
    private RuleType ruleType;
    private boolean enabled;
    private Double thresholdOverride;
    private Double warningOverride;
    private Double criticalOverride;

    public static AnalysisRuleSelectionResponse from(AnalysisRuleSelection selection) {
        return AnalysisRuleSelectionResponse.builder()
                .id(selection.getId())
                .analysisId(selection.getAnalysisId())
                .ruleId(selection.getRuleId())
                .ruleType(selection.getRuleType())
                .enabled(selection.isEnabled())
                .thresholdOverride(selection.getThresholdOverride())
                .warningOverride(selection.getWarningOverride())
                .criticalOverride(selection.getCriticalOverride())
                .build();
    }
}
