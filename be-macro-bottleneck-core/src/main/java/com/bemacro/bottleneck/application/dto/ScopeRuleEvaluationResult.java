package com.bemacro.bottleneck.application.dto;

import com.bemacro.bottleneck.domain.valueobject.RuleType;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

/**
 * Result of evaluating a single rule against metric data within a scope.
 * Used internally by RuleEvaluationService for scope-based evaluation.
 */
@Data
@Builder
public class ScopeRuleEvaluationResult {
    private UUID ruleId;
    private RuleType ruleType;
    private String ruleName;
    private String ruleCode;
    private boolean violated;
    private Severity severity;
    private Double actualValue;
    private Double threshold;
    private String description;
}
