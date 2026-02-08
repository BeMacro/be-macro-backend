package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.port.output.AtomicRuleRepository;
import com.bemacro.bottleneck.application.port.output.CompositeRuleRepository;
import com.bemacro.bottleneck.application.port.output.RuleOverrideRepository;
import com.bemacro.bottleneck.application.port.output.RuleSelectionRepository;
import com.bemacro.bottleneck.domain.entity.*;
import com.bemacro.bottleneck.domain.valueobject.RuleOverride;
import com.bemacro.bottleneck.domain.valueobject.RuleType;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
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
@Service("bottleneckRuleManagementService")
@RequiredArgsConstructor
public class RuleManagementService {

    private final AtomicRuleRepository atomicRuleRepository;
    private final CompositeRuleRepository compositeRuleRepository;
    private final RuleSelectionRepository ruleSelectionRepository;
    private final RuleOverrideRepository ruleOverrideRepository;

    // ============ ATOMIC RULES ============

    /**
     * List all atomic rules (no domain filter). Use this for General Settings / default API.
     */
    public List<AtomicRule> listRules() {
        return atomicRuleRepository.findAll();
    }

    public List<AtomicRule> getAllAtomicRules() {
        return atomicRuleRepository.findAll();
    }

    public List<AtomicRule> getAtomicRulesByDomain(String domain) {
        if (domain == null || domain.isBlank()) {
            return listRules();
        }
        return atomicRuleRepository.findByDomain(domain);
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

    /**
     * List all composite rules (no domain filter).
     */
    public List<CompositeRule> listCompositeRules() {
        return compositeRuleRepository.findAll();
    }

    public List<CompositeRule> getAllCompositeRules() {
        return compositeRuleRepository.findAll();
    }

    public List<CompositeRule> getCompositeRulesByDomain(String domain) {
        if (domain == null || domain.isBlank()) {
            return getAllCompositeRules();
        }
        return compositeRuleRepository.findByDomain(domain);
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
        existing.setDomain(updatedRule.getDomain());
        existing.setEnabled(updatedRule.isEnabled());
        existing.setAllowOverride(updatedRule.isAllowOverride());

        existing.getConditionGroups().clear();
        for (ConditionGroup group : updatedRule.getConditionGroups()) {
            existing.addConditionGroup(group);
        }

        return compositeRuleRepository.save(existing);
    }

    @Transactional
    public void deleteCompositeRule(UUID id) {
        Assert.requireState(compositeRuleRepository.existsById(id),
                ErrorCode.NOT_FOUND,
                "error.compositeRuleNotFound",
                id);
        log.info("Deleting composite rule: {}", id);
        compositeRuleRepository.deleteById(id);
    }

    // ============ RULE SELECTIONS ============

    public List<RuleSelection> getRuleSelections(String scopeType, UUID scopeId) {
        return ruleSelectionRepository.findByScope(scopeType, scopeId);
    }

    public List<RuleSelection> getEnabledRuleSelections(String scopeType, UUID scopeId) {
        return ruleSelectionRepository.findByScopeAndEnabled(scopeType, scopeId, true);
    }

    @Transactional
    public List<RuleSelection> saveRuleSelections(String scopeType, UUID scopeId,
            List<RuleSelection> selections) {
        ruleSelectionRepository.deleteByScope(scopeType, scopeId);

        selections.forEach(s -> {
            s.setScopeType(scopeType);
            s.setScopeId(scopeId);
        });

        return ruleSelectionRepository.saveAll(selections);
    }

    @Transactional
    public List<RuleSelection> initializeDefaultRuleSelections(String scopeType, UUID scopeId) {
        ruleSelectionRepository.deleteByScope(scopeType, scopeId);

        List<RuleSelection> selections = new java.util.ArrayList<>();

        for (AtomicRule rule : atomicRuleRepository.findAll()) {
            selections.add(RuleSelection.builder()
                    .scopeType(scopeType)
                    .scopeId(scopeId)
                    .ruleId(rule.getId())
                    .ruleType(RuleType.ATOMIC)
                    .enabled(rule.isEnabledByDefault())
                    .build());
        }

        for (CompositeRule rule : compositeRuleRepository.findByEnabled(true)) {
            selections.add(RuleSelection.builder()
                    .scopeType(scopeType)
                    .scopeId(scopeId)
                    .ruleId(rule.getId())
                    .ruleType(RuleType.COMPOSITE)
                    .enabled(true)
                    .build());
        }

        return ruleSelectionRepository.saveAll(selections);
    }

    // ============ ANALYSIS RULE OVERRIDES ============

    /**
     * Get per-analysis rule overrides (by analysisId). No domain parameter.
     */
    public List<RuleOverride> getOverridesForAnalysis(UUID analysisId) {
        return ruleOverrideRepository.findByAnalysisId(analysisId);
    }

    /**
     * Save per-analysis rule overrides.
     */
    @Transactional
    public void saveOverridesForAnalysis(UUID analysisId, List<RuleOverride> overrides) {
        ruleOverrideRepository.saveOverrides(analysisId, overrides != null ? overrides : List.of());
    }
}
