package com.bemacro.bottleneck.domain.entity;

import com.bemacro.bottleneck.domain.valueobject.RuleType;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleSelection {

    private UUID id;

    private String scopeType;

    private UUID scopeId;

    private UUID ruleId;

    private RuleType ruleType;

    @Builder.Default
    private boolean enabled = true;

    private Double thresholdOverride;

    private Double warningOverride;

    private Double criticalOverride;

    @Builder.Default
    private Instant createdAt = Instant.now();

    public Double getEffectiveThreshold(Double defaultValue) {
        return thresholdOverride != null ? thresholdOverride : defaultValue;
    }

    public Double getEffectiveWarningThreshold(Double defaultValue) {
        return warningOverride != null ? warningOverride : defaultValue;
    }

    public Double getEffectiveCriticalThreshold(Double defaultValue) {
        return criticalOverride != null ? criticalOverride : defaultValue;
    }
}
