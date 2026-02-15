package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.RuleEvaluationResult;
import com.bemacro.bottleneck.application.port.input.BottleneckMetricPort;
import com.bemacro.bottleneck.application.service.RuleEvaluationService.AtomicRuleWithSelection;
import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Generic bottleneck detection engine.
 *
 * This engine orchestrates the detection process:
 * 1. Gets enabled rules for the scope
 * 2. Finds the appropriate metric port for the context type
 * 3. Calls the port to evaluate each rule
 * 4. Calculates severity based on rule thresholds
 * 5. Returns results in standard BottleneckResultDto format
 *
 * Module-specific logic (calculating metrics, generating root causes)
 * is delegated to the BottleneckMetricPort implementations.
 */
@Slf4j
@Service
public class GenericBottleneckDetectionEngine {

    private final RuleEvaluationService ruleEvaluationService;
    private final Map<String, BottleneckMetricPort> metricPortMap;

    public GenericBottleneckDetectionEngine(
            RuleEvaluationService ruleEvaluationService,
            List<BottleneckMetricPort> metricPorts) {
        this.ruleEvaluationService = ruleEvaluationService;
        this.metricPortMap = metricPorts.stream()
                .collect(Collectors.toMap(
                        BottleneckMetricPort::getContextType,
                        Function.identity(),
                        (a, b) -> {
                            log.warn("Duplicate BottleneckMetricPort for context type: {}", a.getContextType());
                            return a;
                        }
                ));
        log.info("GenericBottleneckDetectionEngine initialized with {} metric ports: {}",
                metricPortMap.size(), metricPortMap.keySet());
    }

    /**
     * Runs bottleneck detection for the given context and date range.
     *
     * @param contextId The analysis ID (development or specification)
     * @param contextType "DEVELOPMENT" or "SPECIFICATION"
     * @param rangeStart Start of the date range
     * @param rangeEnd End of the date range
     * @return List of detected bottlenecks in standard format
     */
    public List<BottleneckResultDto> runDetection(
            UUID contextId,
            String contextType,
            Instant rangeStart,
            Instant rangeEnd) {

        log.info("Running generic detection for context {} type {} range {} to {}",
                contextId, contextType, rangeStart, rangeEnd);

        // Get the appropriate metric port for this context type
        BottleneckMetricPort metricPort = metricPortMap.get(contextType);
        if (metricPort == null) {
            log.warn("No BottleneckMetricPort found for context type: {}", contextType);
            return List.of();
        }

        // Get all enabled rules for this scope
        List<AtomicRuleWithSelection> rulesWithSelections =
                ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", contextId);

        // Filter to only enabled rules that this port supports
        Set<String> supportedCodes = metricPort.getSupportedRuleCodes();
        List<AtomicRuleWithSelection> enabledRules = rulesWithSelections.stream()
                .filter(AtomicRuleWithSelection::isEnabled)
                .filter(r -> supportedCodes.contains(r.getRule().getCode()))
                .toList();

        log.debug("Found {} enabled rules for context {}", enabledRules.size(), contextId);

        List<BottleneckResultDto> results = new ArrayList<>();
        Instant detectedAt = Instant.now();

        for (AtomicRuleWithSelection ruleWithSelection : enabledRules) {
            AtomicRule rule = ruleWithSelection.getRule();

            try {
                // Call the module to evaluate this rule
                RuleEvaluationResult evalResult = metricPort.evaluateRule(
                        contextId, rule, rangeStart, rangeEnd);

                if (evalResult != null && evalResult.isBottleneckDetected()) {
                    // Calculate severity based on thresholds
                    Severity severity = calculateSeverity(
                            evalResult.getMetricValue(),
                            rule,
                            ruleWithSelection);

                    // Convert to standard DTO
                    BottleneckResultDto dto = BottleneckResultDto.builder()
                            .contextId(contextId)
                            .ruleCode(rule.getCode())
                            .severity(severity.name())
                            .rootCauseMessage(evalResult.getRootCauseMessage())
                            .subjectType(evalResult.getSubjectType())
                            .subjectId(evalResult.getSubjectId())
                            .affectedCount(evalResult.getAffectedCount())
                            .payload(evalResult.getPayload())
                            .detectedAt(detectedAt)
                            .dateRangeStart(rangeStart)
                            .dateRangeEnd(rangeEnd)
                            .build();

                    results.add(dto);
                    log.debug("Detected bottleneck: {} severity={} affected={}",
                            rule.getCode(), severity, evalResult.getAffectedCount());
                }
            } catch (Exception e) {
                log.error("Error evaluating rule {} for context {}: {}",
                        rule.getCode(), contextId, e.getMessage(), e);
            }
        }

        // Sort by severity (CRITICAL first)
        results.sort(Comparator.comparing(r -> severityOrder(r.getSeverity())));

        log.info("Detection complete for context {}: {} bottlenecks found", contextId, results.size());
        return results;
    }

    /**
     * Calculates severity based on metric value and rule thresholds.
     */
    private Severity calculateSeverity(
            double metricValue,
            AtomicRule rule,
            AtomicRuleWithSelection ruleWithSelection) {

        Double criticalThreshold = ruleWithSelection.getEffectiveCriticalThreshold();
        Double warningThreshold = ruleWithSelection.getEffectiveWarningThreshold();

        // Check critical first
        if (criticalThreshold != null && rule.getDefaultOperator().evaluate(metricValue, criticalThreshold)) {
            return Severity.CRITICAL;
        }

        // Then warning
        if (warningThreshold != null && rule.getDefaultOperator().evaluate(metricValue, warningThreshold)) {
            return Severity.WARNING;
        }

        // Default to INFO or rule's default severity
        return rule.getDefaultSeverity() != null ? rule.getDefaultSeverity() : Severity.INFO;
    }

    private int severityOrder(String severity) {
        return switch (severity) {
            case "CRITICAL" -> 0;
            case "WARNING" -> 1;
            case "INFO" -> 2;
            default -> 99;
        };
    }

    /**
     * Gets the metric port for a context type.
     * Useful for controllers that need to get affected items directly.
     */
    public Optional<BottleneckMetricPort> getMetricPort(String contextType) {
        return Optional.ofNullable(metricPortMap.get(contextType));
    }
}
