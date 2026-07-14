package com.bemacro.bottleneck.infrastructure.adapter.persistence.entity;

import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "composite_rules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompositeRuleJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "root_logic", nullable = false, length = 10)
    private LogicOperator rootLogic;

    @OneToMany(mappedBy = "compositeRule", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<ConditionGroupJpaEntity> conditionGroups = new ArrayList<>();

    @Column
    @Builder.Default
    private boolean enabled = true;

    @Column(name = "allow_override")
    @Builder.Default
    private boolean allowOverride = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "created_by", length = 100)
    private String createdBy;
}
