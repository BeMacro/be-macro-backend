package com.bemacro.bottleneck.domain.entity;

import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AtomicRule {

    private UUID id;

    private String code;

    private String name;

    private String description;

    private String metricType;

    private Operator defaultOperator;

    private Double defaultValue;

    private Double warningThreshold;

    private Double criticalThreshold;

    private Severity defaultSeverity;

    @Builder.Default
    private boolean systemDefined = true;

    @Builder.Default
    private boolean enabledByDefault = true;

    @Builder.Default
    private boolean allowOverride = true;

    @Builder.Default
    private Instant createdAt = Instant.now();

    private String domain;

    public boolean evaluate(double value) {
        return defaultOperator.evaluate(value, defaultValue);
    }

    public Severity getSeverityFor(double value) {
        if (criticalThreshold != null && defaultOperator.evaluate(value, criticalThreshold)) {
            return Severity.CRITICAL;
        }
        if (warningThreshold != null && defaultOperator.evaluate(value, warningThreshold)) {
            return Severity.WARNING;
        }
        return null;
    }
}
