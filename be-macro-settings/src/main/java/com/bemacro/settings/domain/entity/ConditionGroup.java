package com.bemacro.settings.domain.entity;

import com.bemacro.settings.domain.valueobject.LogicOperator;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A group of conditions combined with a logic operator.
 * Supports nesting for complex expressions like (A AND B) OR (C AND D).
 */
@Entity
@Table(name = "condition_groups")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "composite_rule_id")
    private CompositeRule compositeRule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_group_id")
    private ConditionGroup parentGroup;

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
    private List<RuleCondition> conditions = new ArrayList<>();

    @OneToMany(mappedBy = "parentGroup", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<ConditionGroup> nestedGroups = new ArrayList<>();

    /**
     * Evaluates this group against a map of metric values.
     */
    public boolean evaluate(Map<String, Double> metricValues) {
        boolean result;

        if (logic == LogicOperator.AND) {
            // All conditions must be true
            result = conditions.stream()
                    .allMatch(c -> {
                        Double value = metricValues.get(c.getMetricType().name());
                        return value != null && c.evaluate(value);
                    });
            
            // All nested groups must be true
            if (result && !nestedGroups.isEmpty()) {
                result = nestedGroups.stream().allMatch(g -> g.evaluate(metricValues));
            }
        } else {
            // Any condition can be true
            result = conditions.stream()
                    .anyMatch(c -> {
                        Double value = metricValues.get(c.getMetricType().name());
                        return value != null && c.evaluate(value);
                    });
            
            // Or any nested group can be true
            if (!result && !nestedGroups.isEmpty()) {
                result = nestedGroups.stream().anyMatch(g -> g.evaluate(metricValues));
            }
        }

        return negated ? !result : result;
    }

    public void addCondition(RuleCondition condition) {
        condition.setConditionGroup(this);
        condition.setOrderIndex(conditions.size());
        conditions.add(condition);
    }

    public void addNestedGroup(ConditionGroup group) {
        group.setParentGroup(this);
        group.setOrderIndex(nestedGroups.size());
        nestedGroups.add(group);
    }
}
