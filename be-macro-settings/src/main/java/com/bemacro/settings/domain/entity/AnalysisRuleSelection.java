package com.bemacro.settings.domain.entity;

import com.bemacro.settings.domain.valueobject.RuleType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a rule selection for a specific development analysis.
 * Allows enabling/disabling rules and overriding thresholds per analysis.
 */
@Entity
@Table(name = "analysis_rule_selections")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisRuleSelection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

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
