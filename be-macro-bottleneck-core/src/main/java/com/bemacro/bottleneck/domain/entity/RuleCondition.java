package com.bemacro.bottleneck.domain.entity;

import com.bemacro.bottleneck.domain.valueobject.Operator;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleCondition {

    private UUID id;

    private ConditionGroup conditionGroup;

    private String metricType;

    private Operator operator;

    private Double value;

    @Builder.Default
    private Integer orderIndex = 0;

    public boolean evaluate(double metricValue) {
        return operator.evaluate(metricValue, value);
    }
}
