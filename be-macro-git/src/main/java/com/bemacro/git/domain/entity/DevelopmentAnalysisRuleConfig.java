package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Configuration overrides for bottleneck rules specific to a Development Analysis.
 * Stores only values that are overridden.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentAnalysisRuleConfig {

    private UUID id;

    /**
     * The analysis this rule config belongs to.
     */
    private DevelopmentAnalysis developmentAnalysis;

    /**
     * Rule code (e.g., "HIGH_CYCLE_TIME", "LOW_REVIEW_COVERAGE").
     */
    private String ruleCode;

    /**
     * Whether this rule is enabled for this analysis.
     */
    private Boolean enabled;

    /**
     * Threshold value for the rule.
     */
    private Double threshold;

    /**
     * Warning threshold value.
     */
    private Double warningThreshold;

    /**
     * Critical threshold value.
     */
    private Double criticalThreshold;
}