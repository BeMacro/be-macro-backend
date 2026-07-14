package com.bemacro.bottleneck.domain.entity;

import com.bemacro.bottleneck.domain.valueobject.LogicOperator;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompositeRule {

    private UUID id;

    private String name;

    private String description;

    private Severity severity;

    private LogicOperator rootLogic;

    @Builder.Default
    private List<ConditionGroup> conditionGroups = new ArrayList<>();

    @Builder.Default
    private boolean enabled = true;

    @Builder.Default
    private boolean allowOverride = true;

    @Builder.Default
    private Instant createdAt = Instant.now();

    private String createdBy;

    public boolean evaluate(Map<String, Double> metricValues) {
        if (conditionGroups.isEmpty()) {
            return false;
        }

        return switch (rootLogic) {
            case AND -> conditionGroups.stream().allMatch(g -> g.evaluate(metricValues));
            case OR -> conditionGroups.stream().anyMatch(g -> g.evaluate(metricValues));
        };
    }

    public void addConditionGroup(ConditionGroup group) {
        group.setCompositeRule(this);
        group.setOrderIndex(conditionGroups.size());
        conditionGroups.add(group);
    }
}
