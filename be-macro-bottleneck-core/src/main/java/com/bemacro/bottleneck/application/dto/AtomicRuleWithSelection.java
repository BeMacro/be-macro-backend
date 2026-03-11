package com.bemacro.bottleneck.application.dto;

import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.domain.entity.RuleSelection;
import lombok.Builder;
import lombok.Data;

/**
 * Pairs an AtomicRule with its RuleSelection for a given scope.
 * Provides effective threshold calculations considering overrides.
 */
@Data
@Builder
public class AtomicRuleWithSelection {
    private AtomicRule rule;
    private RuleSelection selection;

    public boolean isEnabled() {
        return selection != null ? selection.isEnabled() : rule.isEnabledByDefault();
    }

    public Double getEffectiveThreshold() {
        if (selection != null && selection.getThresholdOverride() != null) {
            return selection.getThresholdOverride();
        }
        return rule.getDefaultValue();
    }

    public Double getEffectiveWarningThreshold() {
        if (selection != null && selection.getWarningOverride() != null) {
            return selection.getWarningOverride();
        }
        return rule.getWarningThreshold();
    }

    public Double getEffectiveCriticalThreshold() {
        if (selection != null && selection.getCriticalOverride() != null) {
            return selection.getCriticalOverride();
        }
        return rule.getCriticalThreshold();
    }
}
