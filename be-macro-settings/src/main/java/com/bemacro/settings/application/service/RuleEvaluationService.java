package com.bemacro.settings.application.service;

import com.bemacro.settings.application.port.output.AnalysisRuleSelectionRepository;
import com.bemacro.settings.application.port.output.AtomicRuleRepository;
import com.bemacro.settings.application.port.output.CompositeRuleRepository;
import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.entity.AtomicRule;
import com.bemacro.settings.domain.entity.CompositeRule;
import com.bemacro.settings.domain.valueobject.RuleType;
import com.bemacro.settings.domain.valueobject.Severity;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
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
    private final AnalysisRuleSelectionRepository analysisRuleSelectionRepository;

    /**
     * Result of evaluating a single rule.
     */
    @Data
    @Builder
    public static class RuleEvaluationResult {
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

    /**
     * Evaluates all enabled rules for an analysis against provided metric values.
     */
    @Transactional(readOnly = true)
    public List<RuleEvaluationResult> evaluateRulesForAnalysis(UUID analysisId, Map<String, Double> metricValues) {
        List<AnalysisRuleSelection> enabledSelections = 
                analysisRuleSelectionRepository.findByAnalysisIdAndEnabled(analysisId, true);
        
        List<RuleEvaluationResult> results = new ArrayList<>();
        
        // Group by rule type
        Map<RuleType, List<AnalysisRuleSelection>> byType = enabledSelections.stream()
                .collect(Collectors.groupingBy(AnalysisRuleSelection::getRuleType));
        
        // Evaluate atomic rules
        List<AnalysisRuleSelection> atomicSelections = byType.getOrDefault(RuleType.ATOMIC, List.of());
        for (AnalysisRuleSelection selection : atomicSelections) {
            atomicRuleRepository.findById(selection.getRuleId())
                    .ifPresent(rule -> {
                        RuleEvaluationResult result = evaluateAtomicRule(rule, selection, metricValues);
                        if (result != null) {
                            results.add(result);
                        }
                    });
        }
        
        // Evaluate composite rules
        List<AnalysisRuleSelection> compositeSelections = byType.getOrDefault(RuleType.COMPOSITE, List.of());
        for (AnalysisRuleSelection selection : compositeSelections) {
            compositeRuleRepository.findById(selection.getRuleId())
                    .ifPresent(rule -> {
                        RuleEvaluationResult result = evaluateCompositeRule(rule, metricValues);
                        if (result != null) {
                            results.add(result);
                        }
                    });
        }
        
        // Sort by severity (CRITICAL first)
        results.sort(Comparator.comparing(r -> r.getSeverity() != null ? r.getSeverity().ordinal() : 999));
        
        return results;
    }

    /**
     * Evaluates a single atomic rule.
     */
    private RuleEvaluationResult evaluateAtomicRule(AtomicRule rule, 
            AnalysisRuleSelection selection, Map<String, Double> metricValues) {
        
        String metricKey = rule.getMetricType().name();
        Double actualValue = metricValues.get(metricKey);
        
        if (actualValue == null) {
            return null; // No data for this metric
        }
        
        // Get effective threshold (override or default)
        double effectiveThreshold = selection.getEffectiveThreshold(rule.getDefaultValue());
        double effectiveWarning = selection.getEffectiveWarningThreshold(rule.getWarningThreshold());
        double effectiveCritical = selection.getEffectiveCriticalThreshold(rule.getCriticalThreshold());
        
        boolean violated = rule.getDefaultOperator().evaluate(actualValue, effectiveThreshold);
        
        Severity severity = null;
        if (violated) {
            if (effectiveCritical != 0 && rule.getDefaultOperator().evaluate(actualValue, effectiveCritical)) {
                severity = Severity.CRITICAL;
            } else if (effectiveWarning != 0 && rule.getDefaultOperator().evaluate(actualValue, effectiveWarning)) {
                severity = Severity.WARNING;
            } else {
                severity = rule.getDefaultSeverity();
            }
        }
        
        return RuleEvaluationResult.builder()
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

    /**
     * Evaluates a composite rule.
     */
    private RuleEvaluationResult evaluateCompositeRule(CompositeRule rule, Map<String, Double> metricValues) {
        boolean violated = rule.evaluate(metricValues);
        
        return RuleEvaluationResult.builder()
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
     * Gets all atomic rules with their effective thresholds for an analysis.
     */
    @Transactional(readOnly = true)
    public List<AtomicRuleWithSelection> getAtomicRulesWithSelections(UUID analysisId) {
        List<AtomicRule> allRules = atomicRuleRepository.findAll();
        List<AnalysisRuleSelection> selections = analysisRuleSelectionRepository.findByAnalysisId(analysisId);
        
        Map<UUID, AnalysisRuleSelection> selectionMap = selections.stream()
                .filter(s -> s.getRuleType() == RuleType.ATOMIC)
                .collect(Collectors.toMap(AnalysisRuleSelection::getRuleId, s -> s));
        
        return allRules.stream()
                .map(rule -> AtomicRuleWithSelection.builder()
                        .rule(rule)
                        .selection(selectionMap.get(rule.getId()))
                        .build())
                .toList();
    }

    @Data
    @Builder
    public static class AtomicRuleWithSelection {
        private AtomicRule rule;
        private AnalysisRuleSelection selection;
        
        public boolean isEnabled() {
            return selection != null ? selection.isEnabled() : rule.isEnabledByDefault();
        }
        
        public Double getEffectiveThreshold() {
            if (selection != null && selection.getThresholdOverride() != null) {
                return selection.getThresholdOverride();
            }
            return rule.getDefaultValue();
        }

        public Double getEffectiveWarningThreshold() {
            if (selection != null && selection.getWarningOverride() != null) {
                return selection.getWarningOverride();
            }
            return rule.getWarningThreshold();
        }

        public Double getEffectiveCriticalThreshold() {
            if (selection != null && selection.getCriticalOverride() != null) {
                return selection.getCriticalOverride();
            }
            return rule.getCriticalThreshold();
        }
    }
}
