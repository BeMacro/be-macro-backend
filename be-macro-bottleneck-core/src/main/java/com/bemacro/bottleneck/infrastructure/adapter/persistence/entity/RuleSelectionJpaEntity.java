package com.bemacro.bottleneck.infrastructure.adapter.persistence.entity;

import com.bemacro.bottleneck.domain.valueobject.RuleType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rule_selections")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleSelectionJpaEntity {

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
}
