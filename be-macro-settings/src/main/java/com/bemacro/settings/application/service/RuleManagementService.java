package com.bemacro.settings.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.settings.application.port.output.AnalysisRuleSelectionRepository;
import com.bemacro.settings.application.port.output.AtomicRuleRepository;
import com.bemacro.settings.application.port.output.CompositeRuleRepository;
import com.bemacro.settings.domain.entity.*;
import com.bemacro.settings.domain.valueobject.RuleType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for managing rules (CRUD operations).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleManagementService {

    private final AtomicRuleRepository atomicRuleRepository;
    private final CompositeRuleRepository compositeRuleRepository;
    private final AnalysisRuleSelectionRepository analysisRuleSelectionRepository;

    // ============ ATOMIC RULES ============

    public List<AtomicRule> getAllAtomicRules() {
        return atomicRuleRepository.findAll();
    }

    public AtomicRule getAtomicRuleById(UUID id) {
        return Assert.requirePresent(
                atomicRuleRepository.findById(id),
                ErrorCode.NOT_FOUND,
                "error.atomicRuleNotFound",
                id
        );
    }

    public AtomicRule getAtomicRuleByCode(String code) {
        return Assert.requirePresent(
                atomicRuleRepository.findByCode(code),
                ErrorCode.NOT_FOUND,
                "error.atomicRuleNotFound",
                code
        );
    }

    @Transactional
    public AtomicRule updateAtomicRuleThresholds(UUID id, Double defaultValue,
            Double warningThreshold, Double criticalThreshold, Boolean enabledByDefault, Boolean allowOverride) {
        AtomicRule rule = getAtomicRuleById(id);

        if (defaultValue != null) {
            rule.setDefaultValue(defaultValue);
        }
        if (warningThreshold != null) {
            rule.setWarningThreshold(warningThreshold);
        }
        if (criticalThreshold != null) {
            rule.setCriticalThreshold(criticalThreshold);
        }
        if (enabledByDefault != null) {
            rule.setEnabledByDefault(enabledByDefault);
        }
        if (allowOverride != null) {
            rule.setAllowOverride(allowOverride);
        }

        return atomicRuleRepository.save(rule);
    }

    // ============ COMPOSITE RULES ============

    public List<CompositeRule> getAllCompositeRules() {
        return compositeRuleRepository.findAll();
    }

    public List<CompositeRule> getEnabledCompositeRules() {
        return compositeRuleRepository.findByEnabled(true);
    }

    public CompositeRule getCompositeRuleById(UUID id) {
        return Assert.requirePresent(
                compositeRuleRepository.findById(id),
                ErrorCode.NOT_FOUND,
                "error.compositeRuleNotFound",
                id
        );
    }

    @Transactional
    public CompositeRule createCompositeRule(CompositeRule rule) {
        log.info("Creating composite rule: {}", rule.getName());
        return compositeRuleRepository.save(rule);
    }

    @Transactional
    public CompositeRule updateCompositeRule(UUID id, CompositeRule updatedRule) {
        CompositeRule existing = getCompositeRuleById(id);

        existing.setName(updatedRule.getName());
        existing.setDescription(updatedRule.getDescription());
        existing.setSeverity(updatedRule.getSeverity());
        existing.setRootLogic(updatedRule.getRootLogic());
        existing.setEnabled(updatedRule.isEnabled());
        existing.setAllowOverride(updatedRule.isAllowOverride());

        // Clear and re-add condition groups
        existing.getConditionGroups().clear();
        for (ConditionGroup group : updatedRule.getConditionGroups()) {
            existing.addConditionGroup(group);
        }

        return compositeRuleRepository.save(existing);
    }

    @Transactional
    public void deleteCompositeRule(UUID id) {
        Assert.requireState(compositeRuleRepository.existsById(id), ErrorCode.NOT_FOUND, "error.compositeRuleNotFound", id);
        log.info("Deleting composite rule: {}", id);
        compositeRuleRepository.deleteById(id);
    }

    // ============ ANALYSIS RULE SELECTIONS ============

    public List<AnalysisRuleSelection> getAnalysisRuleSelections(UUID analysisId) {
        return analysisRuleSelectionRepository.findByAnalysisId(analysisId);
    }

    public List<AnalysisRuleSelection> getEnabledRuleSelectionsForAnalysis(UUID analysisId) {
        return analysisRuleSelectionRepository.findByAnalysisIdAndEnabled(analysisId, true);
    }

    @Transactional
    public List<AnalysisRuleSelection> saveAnalysisRuleSelections(UUID analysisId,
            List<AnalysisRuleSelection> selections) {
        // Clear existing selections
        analysisRuleSelectionRepository.deleteByAnalysisId(analysisId);

        // Set analysis ID on all selections
        selections.forEach(s -> s.setAnalysisId(analysisId));

        return analysisRuleSelectionRepository.saveAll(selections);
    }

    @Transactional
    public AnalysisRuleSelection updateRuleSelection(UUID id, Boolean enabled,
            Double thresholdOverride, Double warningOverride, Double criticalOverride) {
        AnalysisRuleSelection selection = Assert.requirePresent(
                analysisRuleSelectionRepository.findById(id),
                ErrorCode.NOT_FOUND,
                "error.ruleSelectionNotFound",
                id
        );

        if (enabled != null) {
            selection.setEnabled(enabled);
        }
        if (thresholdOverride != null) {
            selection.setThresholdOverride(thresholdOverride);
        }
        if (warningOverride != null) {
            selection.setWarningOverride(warningOverride);
        }
        if (criticalOverride != null) {
            selection.setCriticalOverride(criticalOverride);
        }

        return analysisRuleSelectionRepository.save(selection);
    }

    /**
     * Initializes default rule selections for a new analysis.
     */
    @Transactional
    public List<AnalysisRuleSelection> initializeDefaultRuleSelections(UUID analysisId) {
        List<AtomicRule> atomicRules = atomicRuleRepository.findAll();
        List<CompositeRule> compositeRules = compositeRuleRepository.findByEnabled(true);

        List<AnalysisRuleSelection> selections = new java.util.ArrayList<>();

        // Add atomic rules
        for (AtomicRule rule : atomicRules) {
            selections.add(AnalysisRuleSelection.builder()
                    .analysisId(analysisId)
                    .ruleId(rule.getId())
                    .ruleType(RuleType.ATOMIC)
                    .enabled(rule.isEnabledByDefault())
                    .build());
        }

        // Add composite rules
        for (CompositeRule rule : compositeRules) {
            selections.add(AnalysisRuleSelection.builder()
                    .analysisId(analysisId)
                    .ruleId(rule.getId())
                    .ruleType(RuleType.COMPOSITE)
                    .enabled(true)
                    .build());
        }

        return analysisRuleSelectionRepository.saveAll(selections);
    }
}
