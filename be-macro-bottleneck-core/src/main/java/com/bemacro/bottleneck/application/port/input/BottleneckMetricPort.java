package com.bemacro.bottleneck.application.port.input;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.RuleEvaluationResult;
import com.bemacro.bottleneck.domain.entity.AtomicRule;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port for modules to provide bottleneck metric evaluation.
 *
 * Each module (Git, Specification) implements this interface to:
 * 1. Evaluate rules using domain-specific logic
 * 2. Generate domain-specific root cause messages
 * 3. Provide affected items for drill-down
 *
 * The generic detection engine in core calls this port for each enabled rule.
 */
public interface BottleneckMetricPort {

    /**
     * Returns the context type this port handles.
     * Used by the engine to select the correct port.
     *
     * @return "DEVELOPMENT" for Git module, "SPECIFICATION" for Specification module
     */
    String getContextType();

    /**
     * Returns the set of rule codes this port can evaluate.
     * The engine will only call evaluateRule for rules in this set.
     *
     * @return Set of rule codes (e.g., "SLOW_PICKUP", "OVERSIZED_PR", "ZOMBIE_ITEMS")
     */
    Set<String> getSupportedRuleCodes();

    /**
     * Evaluates a single rule for the given context and date range.
     *
     * The module should:
     * 1. Query domain data (PRs, commits, work items)
     * 2. Calculate the metric value
     * 3. Determine if bottleneck exists (using rule thresholds)
     * 4. Generate domain-specific root cause message
     * 5. Return the result
     *
     * @param contextId The analysis ID (development analysis or specification analysis)
     * @param rule The atomic rule to evaluate
     * @param rangeStart Start of the date range
     * @param rangeEnd End of the date range
     * @return Evaluation result with metric value, root cause, and affected count
     */
    RuleEvaluationResult evaluateRule(UUID contextId, AtomicRule rule, Instant rangeStart, Instant rangeEnd);

    /**
     * Gets the list of affected items for a specific rule.
     * Used for drill-down in the UI.
     *
     * @param contextId The analysis ID
     * @param ruleCode The rule code
     * @param rangeStart Start of the date range
     * @param rangeEnd End of the date range
     * @return List of affected items with details
     */
    List<AffectedItemDto> getAffectedItems(UUID contextId, String ruleCode, Instant rangeStart, Instant rangeEnd);
}
