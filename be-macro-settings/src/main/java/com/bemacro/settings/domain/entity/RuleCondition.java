package com.bemacro.settings.domain.entity;

import com.bemacro.settings.domain.valueobject.MetricType;
import com.bemacro.settings.domain.valueobject.Operator;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * A single condition in a composite rule.
 */
@Entity
@Table(name = "rule_conditions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleCondition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "condition_group_id")
    private ConditionGroup conditionGroup;

    @Enumerated(EnumType.STRING)
    @Column(name = "metric_type", nullable = false, length = 50)
    private MetricType metricType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Operator operator;

    @Column(nullable = false)
    private Double value;

    @Column(name = "order_index")
    @Builder.Default
    private Integer orderIndex = 0;

    /**
     * Evaluates this condition against a metric value.
     */
    public boolean evaluate(double metricValue) {
        return operator.evaluate(metricValue, value);
    }
}
