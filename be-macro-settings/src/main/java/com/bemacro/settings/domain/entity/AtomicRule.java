package com.bemacro.settings.domain.entity;

import com.bemacro.settings.domain.shared.BaseRule;
import com.bemacro.settings.domain.valueobject.MetricType;
import com.bemacro.settings.domain.valueobject.Operator;
import com.bemacro.settings.domain.valueobject.Severity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Atomic rules for development analysis bottleneck detection.
 * Part of the Development bounded context within Settings.
 * These rules evaluate a single metric against a threshold.
 */
@Entity
@Table(name = "atomic_rules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AtomicRule implements BaseRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "metric_type", nullable = false, length = 50)
    private MetricType metricType;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_operator", nullable = false, length = 10)
    private Operator defaultOperator;

    @Column(name = "default_value")
    private Double defaultValue;

    @Column(name = "warning_threshold")
    private Double warningThreshold;

    @Column(name = "critical_threshold")
    private Double criticalThreshold;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_severity", length = 20)
    private Severity defaultSeverity;

    @Column(name = "system_defined")
    @Builder.Default
    private boolean systemDefined = true;

    @Column(name = "enabled_by_default")
    @Builder.Default
    private boolean enabledByDefault = true;

    @Column(name = "allow_override")
    @Builder.Default
    private boolean allowOverride = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    /**
     * Evaluates if a value violates this rule.
     */
    public boolean evaluate(double value) {
        return defaultOperator.evaluate(value, defaultValue);
    }

    /**
     * Gets the severity for a given value.
     */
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
