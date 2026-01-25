package com.bemacro.settings.infrastructure.adapter.web.dto;

import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.valueobject.RuleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class SaveRuleSelectionsRequest {
    
    @NotEmpty
    @Valid
    private List<RuleSelectionItem> selections;

    @Data
    public static class RuleSelectionItem {
        @NotNull
        private UUID ruleId;
        
        @NotNull
        private RuleType ruleType;
        
        private boolean enabled = true;
        
        private Double thresholdOverride;
        private Double warningOverride;
        private Double criticalOverride;
        
        public AnalysisRuleSelection toEntity(UUID analysisId) {
            return AnalysisRuleSelection.builder()
                    .analysisId(analysisId)
                    .ruleId(ruleId)
                    .ruleType(ruleType)
                    .enabled(enabled)
                    .thresholdOverride(thresholdOverride)
                    .warningOverride(warningOverride)
                    .criticalOverride(criticalOverride)
                    .build();
        }
    }
}
