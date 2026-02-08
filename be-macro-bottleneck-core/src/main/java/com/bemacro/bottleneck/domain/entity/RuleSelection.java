package com.bemacro.bottleneck.domain.entity;

import com.bemacro.bottleneck.domain.valueobject.RuleType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a rule selection for a specific scope.
 */
@Entity
@Table(name = "rule_selections")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleSelection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scope_type", nullable = false, length = 50)
    private String scopeType;

    @Column(name = "scope_id", nullable = false)
    private UUID scopeId;

    @Column(name = "rule_id", nullable = false)
    private UUID ruleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 20)
    private RuleType ruleType;

    @Column
    @Builder.Default
    private boolean enabled = true;

    @Column(name = "threshold_override")
    private Double thresholdOverride;

    @Column(name = "warning_override")
    private Double warningOverride;

    @Column(name = "critical_override")
    private Double criticalOverride;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    /**
     * Gets the effective threshold (override or default).
     */
    public Double getEffectiveThreshold(Double defaultValue) {
        return thresholdOverride != null ? thresholdOverride : defaultValue;
    }

    /**
     * Gets the effective warning threshold.
     */
    public Double getEffectiveWarningThreshold(Double defaultValue) {
        return warningOverride != null ? warningOverride : defaultValue;
    }

    /**
     * Gets the effective critical threshold.
     */
    public Double getEffectiveCriticalThreshold(Double defaultValue) {
        return criticalOverride != null ? criticalOverride : defaultValue;
    }
}
