package com.bemacro.bottleneck.domain.entity;

import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionGroup {

    private UUID id;

    private CompositeRule compositeRule;

    private ConditionGroup parentGroup;

    private LogicOperator logic;

    @Builder.Default
    private boolean negated = false;

    @Builder.Default
    private Integer orderIndex = 0;

    @Builder.Default
    private List<RuleCondition> conditions = new ArrayList<>();

    @Builder.Default
    private List<ConditionGroup> nestedGroups = new ArrayList<>();

    public boolean evaluate(Map<String, Double> metricValues) {
        boolean result = switch (logic) {
            case AND -> {
                boolean andResult = conditions.stream()
                        .allMatch(c -> {
                            Double value = metricValues.get(c.getMetricType());
                            return value != null && c.evaluate(value);
                        });

                if (andResult && !nestedGroups.isEmpty()) {
                    andResult = nestedGroups.stream().allMatch(g -> g.evaluate(metricValues));
                }
                yield andResult;
            }
            case OR -> {
                boolean orResult = conditions.stream()
                        .anyMatch(c -> {
                            Double value = metricValues.get(c.getMetricType());
                            return value != null && c.evaluate(value);
                        });

                if (!orResult && !nestedGroups.isEmpty()) {
                    orResult = nestedGroups.stream().anyMatch(g -> g.evaluate(metricValues));
                }
                yield orResult;
            }
        };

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
