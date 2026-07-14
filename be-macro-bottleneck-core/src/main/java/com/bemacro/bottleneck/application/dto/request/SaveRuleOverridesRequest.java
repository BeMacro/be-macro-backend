package com.bemacro.bottleneck.application.dto.request;

import com.bemacro.bottleneck.domain.valueobject.RuleOverride;
import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
public class SaveRuleOverridesRequest {

    @Valid
    private List<RuleOverrideItem> overrides;

    public List<RuleOverride> toDomainList() {
        if (overrides == null) {
            return List.of();
        }
        return overrides.stream()
                .map(RuleOverrideItem::toDomain)
                .toList();
    }

    @Data
    public static class RuleOverrideItem {
        private String ruleCode;
        private Boolean enabled;
        private Double threshold;
        private Double warningThreshold;
        private Double criticalThreshold;

        public RuleOverride toDomain() {
            return RuleOverride.builder()
                    .ruleCode(ruleCode)
                    .enabled(enabled)
                    .threshold(threshold)
                    .warningThreshold(warningThreshold)
                    .criticalThreshold(criticalThreshold)
                    .build();
        }
    }
}
