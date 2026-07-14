package com.bemacro.bottleneck.infrastructure.adapter.persistence.entity;

import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "condition_groups")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionGroupJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "composite_rule_id")
    private CompositeRuleJpaEntity compositeRule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_group_id")
    private ConditionGroupJpaEntity parentGroup;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LogicOperator logic;

    @Column
    @Builder.Default
    private boolean negated = false;

    @Column(name = "order_index")
    @Builder.Default
    private Integer orderIndex = 0;

    @OneToMany(mappedBy = "conditionGroup", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<RuleConditionJpaEntity> conditions = new ArrayList<>();

    @OneToMany(mappedBy = "parentGroup", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<ConditionGroupJpaEntity> nestedGroups = new ArrayList<>();
}
