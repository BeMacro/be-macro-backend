package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.dto.ScopeRuleEvaluationResult;
import com.bemacro.bottleneck.application.port.output.AtomicRuleRepository;
import com.bemacro.bottleneck.application.port.output.CompositeRuleRepository;
import com.bemacro.bottleneck.application.port.output.RuleSelectionRepository;
import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.domain.entity.CompositeRule;
import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.domain.valueobject.BottleneckResult;
import com.bemacro.bottleneck.domain.valueobject.RootCause;
import com.bemacro.bottleneck.domain.valueobject.RuleType;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Service for evaluating rules against metric data.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleEvaluationService {

    private final AtomicRuleRepository atomicRuleRepository;
    private final CompositeRuleRepository compositeRuleRepository;
    private final RuleSelectionRepository ruleSelectionRepository;

    /**
     * Evaluates all enabled rules for a scope against provided metric values.
     */
    @Transactional(readOnly = true)
    public List<ScopeRuleEvaluationResult> evaluateRulesForScope(
            String scopeType,
            UUID scopeId,
            Map<String, Double> metricValues) {
        List<RuleSelection> enabledSelections =
                ruleSelectionRepository.findByScopeAndEnabled(scopeType, scopeId, true);

        List<ScopeRuleEvaluationResult> results = new ArrayList<>();

        Map<RuleType, List<RuleSelection>> byType = enabledSelections.stream()
                .collect(Collectors.groupingBy(RuleSelection::getRuleType));

        List<RuleSelection> atomicSelections = byType.getOrDefault(RuleType.ATOMIC, List.of());
        for (RuleSelection selection : atomicSelections) {
            atomicRuleRepository.findById(selection.getRuleId())
                    .ifPresent(rule -> {
                        ScopeRuleEvaluationResult result = evaluateAtomicRule(rule, selection, metricValues);
                        if (Objects.nonNull(result)) {
                            results.add(result);
                        }
                    });
        }

        List<RuleSelection> compositeSelections = byType.getOrDefault(RuleType.COMPOSITE, List.of());
        for (RuleSelection selection : compositeSelections) {
            compositeRuleRepository.findById(selection.getRuleId())
                    .ifPresent(rule -> {
                        ScopeRuleEvaluationResult result = evaluateCompositeRule(rule, metricValues);
                        if (Objects.nonNull(result)) {
                            results.add(result);
                        }
                    });
        }

        results.sort(Comparator.comparing(r -> Objects.nonNull(r.getSeverity()) ? r.getSeverity().ordinal() : 999));

        return results;
    }

    private ScopeRuleEvaluationResult evaluateAtomicRule(AtomicRule rule,
            RuleSelection selection, Map<String, Double> metricValues) {

        String metricKey = rule.getMetricType();
        Double actualValue = metricValues.get(metricKey);

        if (Objects.isNull(actualValue)) {
            return null;
        }

        Double effectiveThreshold = selection.getEffectiveThreshold(rule.getDefaultValue());
        Double effectiveWarning = selection.getEffectiveWarningThreshold(rule.getWarningThreshold());
        Double effectiveCritical = selection.getEffectiveCriticalThreshold(rule.getCriticalThreshold());

        // Null-safe threshold check
        if (Objects.isNull(effectiveThreshold)) {
            return null;
        }

        boolean violated = rule.getDefaultOperator().evaluate(actualValue, effectiveThreshold);

        Severity severity = null;
        if (violated) {
            // Use null check instead of != 0 for proper threshold validation
            if (Objects.nonNull(effectiveCritical) && rule.getDefaultOperator().evaluate(actualValue, effectiveCritical)) {
                severity = Severity.CRITICAL;
            } else if (Objects.nonNull(effectiveWarning) && rule.getDefaultOperator().evaluate(actualValue, effectiveWarning)) {
                severity = Severity.WARNING;
            } else {
                severity = rule.getDefaultSeverity();
            }
        }

        return ScopeRuleEvaluationResult.builder()
                .ruleId(rule.getId())
                .ruleType(RuleType.ATOMIC)
                .ruleName(rule.getName())
                .ruleCode(rule.getCode())
                .violated(violated)
                .severity(severity)
                .actualValue(actualValue)
                .threshold(effectiveThreshold)
                .description(rule.getDescription())
                .build();
    }

    private ScopeRuleEvaluationResult evaluateCompositeRule(CompositeRule rule, Map<String, Double> metricValues) {
        boolean violated = rule.evaluate(metricValues);

        return ScopeRuleEvaluationResult.builder()
                .ruleId(rule.getId())
                .ruleType(RuleType.COMPOSITE)
                .ruleName(rule.getName())
                .ruleCode(null)
                .violated(violated)
                .severity(violated ? rule.getSeverity() : null)
                .actualValue(null)
                .threshold(null)
                .description(rule.getDescription())
                .build();
    }

    /**
     * Gets all atomic rules with their effective thresholds for a scope.
     */
    @Transactional(readOnly = true)
    public List<AtomicRuleWithSelection> getAtomicRulesWithSelections(String scopeType, UUID scopeId) {
        List<AtomicRule> allRules = atomicRuleRepository.findAll();
        List<RuleSelection> selections = ruleSelectionRepository.findByScope(scopeType, scopeId);

        Map<UUID, RuleSelection> selectionMap = selections.stream()
                .filter(s -> s.getRuleType() == RuleType.ATOMIC)
                .collect(Collectors.toMap(RuleSelection::getRuleId, s -> s));

        return allRules.stream()
                .map(rule -> AtomicRuleWithSelection.builder()
                        .rule(rule)
                        .selection(selectionMap.get(rule.getId()))
                        .build())
                .toList();
    }

    /**
     * Evaluates enabled rules and returns only violated ones as bottleneck results with root cause.
     * Use this for bottleneck detection and persistence (e.g. via BottleneckRepository).
     */
    @Transactional(readOnly = true)
    public List<BottleneckResult> evaluateBottlenecks(String scopeType, UUID scopeId,
            Map<String, Double> metricValues) {
        List<ScopeRuleEvaluationResult> all = evaluateRulesForScope(scopeType, scopeId, metricValues);
        return all.stream()
                .filter(r -> r.isViolated() && Objects.nonNull(r.getSeverity()))
                .map(this::toBottleneckResult)
                .toList();
    }

    private BottleneckResult toBottleneckResult(ScopeRuleEvaluationResult r) {
        String message = buildRootCauseMessage(r);
        RootCause rootCause = RootCause.builder()
                .ruleCode(r.getRuleCode())
                .metricType(Objects.nonNull(r.getRuleCode()) ? resolveMetricTypeForRule(r.getRuleId()) : null)
                .actualValue(r.getActualValue())
                .threshold(r.getThreshold())
                .message(message)
                .build();
        return BottleneckResult.builder()
                .ruleId(r.getRuleId())
                .ruleCode(r.getRuleCode())
                .ruleName(r.getRuleName())
                .severity(r.getSeverity())
                .actualValue(r.getActualValue())
                .threshold(r.getThreshold())
                .rootCause(rootCause)
                .build();
    }

    private String resolveMetricTypeForRule(UUID ruleId) {
        return atomicRuleRepository.findById(ruleId)
                .map(AtomicRule::getMetricType)
                .orElse(null);
    }

    private String buildRootCauseMessage(ScopeRuleEvaluationResult r) {
        if (Objects.nonNull(r.getActualValue()) && Objects.nonNull(r.getThreshold())) {
            return String.format("%s: actual=%.2f, threshold=%.2f", r.getRuleName(),
                    r.getActualValue(), r.getThreshold());
        }
        return Objects.nonNull(r.getRuleName()) ? r.getRuleName() : r.getRuleCode();
    }
}
