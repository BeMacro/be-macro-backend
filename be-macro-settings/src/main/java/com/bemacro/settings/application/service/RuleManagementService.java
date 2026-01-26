package com.bemacro.settings.application.service;

import com.bemacro.settings.application.port.output.AnalysisRuleSelectionRepository;
import com.bemacro.settings.application.port.output.AtomicRuleRepository;
import com.bemacro.settings.application.port.output.CompositeRuleRepository;
import com.bemacro.settings.domain.entity.*;
import com.bemacro.settings.application.dto.RuleOverrideConfig;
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
        return atomicRuleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Atomic rule not found: " + id));
    }

    public AtomicRule getAtomicRuleByCode(String code) {
        return atomicRuleRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Atomic rule not found: " + code));
    }

    @Transactional
    public AtomicRule updateAtomicRuleThresholds(UUID id, Double defaultValue, 
            Double warningThreshold, Double criticalThreshold, Boolean enabledByDefault) {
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
        return compositeRuleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Composite rule not found: " + id));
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
        
        // Clear and re-add condition groups
        existing.getConditionGroups().clear();
        for (ConditionGroup group : updatedRule.getConditionGroups()) {
            existing.addConditionGroup(group);
        }
        
        return compositeRuleRepository.save(existing);
    }

    @Transactional
    public void deleteCompositeRule(UUID id) {
        if (!compositeRuleRepository.existsById(id)) {
            throw new IllegalArgumentException("Composite rule not found: " + id);
        }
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
        AnalysisRuleSelection selection = analysisRuleSelectionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rule selection not found: " + id));
        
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

    /**
     * Applies rule overrides to an analysis.
     * Initializes default selections if none exist, then applies overrides.
     */
    @Transactional
    public void applyRuleOverrides(UUID analysisId, List<RuleOverrideConfig> overrides) {
        if (overrides == null || overrides.isEmpty()) {
            // Ensure defaults exist if no overrides provided
            if (analysisRuleSelectionRepository.countByAnalysisId(analysisId) == 0) {
                initializeDefaultRuleSelections(analysisId);
            }
            return;
        }

        // 1. Get existing selections
        List<AnalysisRuleSelection> existingSelections = analysisRuleSelectionRepository.findByAnalysisId(analysisId);

        // 2. If no selections exist, initialize defaults
        if (existingSelections.isEmpty()) {
            existingSelections = initializeDefaultRuleSelections(analysisId);
        }

        // 3. Map rule code to selection for efficient lookup
        // Use atomicRuleRepository to look up rule IDs by code if needed,
        // but selections only store ruleId.
        // We need to fetch rules to map code -> id
        List<AtomicRule> allAtomicRules = atomicRuleRepository.findAll();
        java.util.Map<String, UUID> ruleCodeToId = allAtomicRules.stream()
                .collect(java.util.stream.Collectors.toMap(AtomicRule::getCode, AtomicRule::getId));

        java.util.Map<UUID, AnalysisRuleSelection> selectionByRuleId = existingSelections.stream()
                .collect(java.util.stream.Collectors.toMap(AnalysisRuleSelection::getRuleId, s -> s));

        // 4. Apply overrides
        boolean anyChanged = false;
        for (RuleOverrideConfig override : overrides) {
            UUID ruleId = ruleCodeToId.get(override.ruleCode());
            if (ruleId != null) {
                AnalysisRuleSelection selection = selectionByRuleId.get(ruleId);
                if (selection != null) {
                    if (override.enabled() != null) {
                        selection.setEnabled(override.enabled());
                        anyChanged = true;
                    }
                    if (override.threshold() != null) {
                        selection.setThresholdOverride(override.threshold());
                        anyChanged = true;
                    }
                    if (override.warningThreshold() != null) {
                        selection.setWarningOverride(override.warningThreshold());
                        anyChanged = true;
                    }
                    if (override.criticalThreshold() != null) {
                        selection.setCriticalOverride(override.criticalThreshold());
                        anyChanged = true;
                    }
                }
            } else {
                log.warn("Rule with code {} not found, skipping override", override.ruleCode());
            }
        }

        // 5. Save changes if any
        if (anyChanged) {
            analysisRuleSelectionRepository.saveAll(existingSelections);
        }
    }
}
