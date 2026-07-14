package com.bemacro.bottleneck.infrastructure.adapter.persistence.entity;

import com.bemacro.bottleneck.domain.valueobject.Operator;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "rule_conditions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleConditionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "condition_group_id")
    private ConditionGroupJpaEntity conditionGroup;

    @Column(name = "metric_type", nullable = false, length = 50)
    private String metricType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Operator operator;

    @Column(nullable = false)
    private Double value;

    @Column(name = "order_index")
    @Builder.Default
    private Integer orderIndex = 0;
}
