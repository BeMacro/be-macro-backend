package com.bemacro.bottleneck.application.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * Result of evaluating a single bottleneck rule.
 * Returned by module adapters to the generic detection engine.
 *
 * The module is responsible for:
 * - Calculating the metric value
 * - Generating domain-specific root cause message
 * - Counting affected items
 * - Providing optional payload with additional context
 */
@Data
@Builder
public class RuleEvaluationResult {

    /** The calculated metric value for this rule. */
    private double metricValue;

    /** Whether this rule detected a bottleneck. */
    private boolean bottleneckDetected;

    /** Domain-specific root cause message explaining the bottleneck. */
    private String rootCauseMessage;

    /** Number of affected items. */
    private int affectedCount;

    /** Subject type for categorization (module-defined). */
    private String subjectType;

    /** Optional subject ID when bottleneck is for a specific item. */
    private String subjectId;

    /**
     * Optional domain-specific payload with additional context.
     * Stored as JSONB in database. Content is module-defined.
     */
    private Map<String, Object> payload;

    /**
     * Static factory for "no bottleneck detected" result.
     */
    public static RuleEvaluationResult noBottleneck() {
        return RuleEvaluationResult.builder()
                .bottleneckDetected(false)
                .metricValue(0)
                .affectedCount(0)
                .build();
    }

    /**
     * Static factory for creating a bottleneck result.
     */
    public static RuleEvaluationResult bottleneck(
            double metricValue,
            String rootCauseMessage,
            int affectedCount,
            String subjectType) {
        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(metricValue)
                .rootCauseMessage(rootCauseMessage)
                .affectedCount(affectedCount)
                .subjectType(subjectType)
                .build();
    }
}
