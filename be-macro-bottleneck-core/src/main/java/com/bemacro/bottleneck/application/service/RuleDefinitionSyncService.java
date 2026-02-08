package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.port.input.RuleDefinitionProvider;
import com.bemacro.bottleneck.application.port.output.AtomicRuleRepository;
import com.bemacro.bottleneck.application.port.output.CompositeRuleRepository;
import com.bemacro.bottleneck.domain.definition.AtomicRuleDefinition;
import com.bemacro.bottleneck.domain.definition.CompositeRuleDefinition;
import com.bemacro.bottleneck.domain.definition.ConditionGroupDefinition;
import com.bemacro.bottleneck.domain.definition.RuleConditionDefinition;
import com.bemacro.bottleneck.domain.entity.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Syncs rule definitions provided by modules into persistence.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleDefinitionSyncService {

    private final AtomicRuleRepository atomicRuleRepository;
    private final CompositeRuleRepository compositeRuleRepository;
    private final List<RuleDefinitionProvider> providers;

    @Transactional
    public void syncAll() {
        if (CollectionUtils.isEmpty(providers)) {
            log.info("No RuleDefinitionProvider beans found. Skipping sync.");
            return;
        }

        for (RuleDefinitionProvider provider : providers) {
            syncProvider(provider);
        }
    }

    private void syncProvider(RuleDefinitionProvider provider) {
        String domain = provider.domain();

        for (AtomicRuleDefinition def : provider.atomicRules()) {
            String ruleDomain = def.getDomain() != null ? def.getDomain() : domain;
            if (!atomicRuleRepository.existsByCode(def.getCode())) {
                atomicRuleRepository.save(toAtomicEntity(def, ruleDomain));
            }
        }

        for (CompositeRuleDefinition def : provider.compositeRules()) {
            String ruleDomain = def.getDomain() != null ? def.getDomain() : domain;
            if (!compositeRuleRepository.existsByNameAndDomain(def.getName(), ruleDomain)) {
                compositeRuleRepository.save(toCompositeEntity(def, ruleDomain));
            }
        }
    }

    private AtomicRule toAtomicEntity(AtomicRuleDefinition def, String domain) {
        return AtomicRule.builder()
                .code(def.getCode())
                .name(def.getName())
                .description(def.getDescription())
                .domain(domain)
                .metricType(def.getMetricType())
                .defaultOperator(def.getDefaultOperator())
                .defaultValue(def.getDefaultValue())
                .warningThreshold(def.getWarningThreshold())
                .criticalThreshold(def.getCriticalThreshold())
                .defaultSeverity(def.getDefaultSeverity())
                .systemDefined(def.isSystemDefined())
                .enabledByDefault(def.isEnabledByDefault())
                .allowOverride(def.isAllowOverride())
                .build();
    }

    private CompositeRule toCompositeEntity(CompositeRuleDefinition def, String domain) {
        CompositeRule rule = CompositeRule.builder()
                .name(def.getName())
                .description(def.getDescription())
                .domain(domain)
                .severity(def.getSeverity())
                .rootLogic(def.getRootLogic())
                .enabled(def.isEnabled())
                .allowOverride(def.isAllowOverride())
                .createdBy(def.getCreatedBy())
                .build();

        if (def.getConditionGroups() != null) {
            for (ConditionGroupDefinition groupDef : def.getConditionGroups()) {
                rule.addConditionGroup(mapGroup(groupDef));
            }
        }

        return rule;
    }

    private ConditionGroup mapGroup(ConditionGroupDefinition def) {
        ConditionGroup group = ConditionGroup.builder()
                .logic(def.getLogic())
                .negated(def.isNegated())
                .build();

        for (RuleConditionDefinition condDef : def.getConditions()) {
            group.addCondition(RuleCondition.builder()
                    .metricType(condDef.getMetricType())
                    .operator(condDef.getOperator())
                    .value(condDef.getValue())
                    .build());
        }

        for (ConditionGroupDefinition nested : def.getNestedGroups()) {
            group.addNestedGroup(mapGroup(nested));
        }

        return group;
    }
}
