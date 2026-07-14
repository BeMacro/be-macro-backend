package com.bemacro.bottleneck.application.dto.request;

import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.domain.valueobject.RuleType;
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
    private List<SelectionRequest> selections;

    @Data
    public static class SelectionRequest {
        @NotNull
        private UUID ruleId;

        @NotNull
        private RuleType ruleType;

        private boolean enabled = true;

        private Double thresholdOverride;
        private Double warningOverride;
        private Double criticalOverride;

        public RuleSelection toEntity(String scopeType, UUID scopeId) {
            return RuleSelection.builder()
                    .scopeType(scopeType)
                    .scopeId(scopeId)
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
