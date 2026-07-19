package com.bemacro.bottleneck.infrastructure.adapter.persistence.adapter;

import com.bemacro.bottleneck.application.port.output.AtomicRuleRepository;
import com.bemacro.bottleneck.application.port.output.RuleOverrideRepository;
import com.bemacro.bottleneck.application.port.output.RuleSelectionRepository;
import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.domain.valueobject.RuleOverride;
import com.bemacro.bottleneck.domain.valueobject.RuleType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Default adapter: maps analysisId to scope (ANALYSIS, analysisId) and RuleOverride to RuleSelection.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleOverrideRepositoryAdapter implements RuleOverrideRepository {

    private static final String SCOPE_TYPE_ANALYSIS = "ANALYSIS";

    private final RuleSelectionRepository ruleSelectionRepository;
    private final AtomicRuleRepository atomicRuleRepository;

    @Override
    public List<RuleOverride> findByAnalysisId(UUID analysisId) {
        List<RuleSelection> selections = ruleSelectionRepository.findByScope(SCOPE_TYPE_ANALYSIS, analysisId);
        List<RuleOverride> overrides = new ArrayList<>();
        for (RuleSelection s : selections) {
            if (s.getRuleType() != RuleType.ATOMIC) {
                continue;
            }
            atomicRuleRepository.findById(s.getRuleId())
                    .ifPresent(rule -> overrides.add(RuleOverride.builder()
                            .ruleCode(rule.getCode())
                            .enabled(s.isEnabled())
                            .threshold(s.getThresholdOverride())
                            .warningThreshold(s.getWarningOverride())
                            .criticalThreshold(s.getCriticalOverride())
                            .build()));
        }
        return overrides;
    }

    @Override
    public void saveOverrides(UUID analysisId, List<RuleOverride> overrides) {
        ruleSelectionRepository.deleteByScope(SCOPE_TYPE_ANALYSIS, analysisId);
        if (CollectionUtils.isEmpty(overrides)) {
            return;
        }
        List<RuleSelection> selections = new ArrayList<>();
        for (RuleOverride o : overrides) {
            AtomicRule rule = atomicRuleRepository.findByCode(o.getRuleCode()).orElse(null);
            if (Objects.isNull(rule)) {
                log.warn("Rule not found for code: {}, skipping override", o.getRuleCode());
                continue;
            }
            RuleSelection sel = RuleSelection.builder()
                    .scopeType(SCOPE_TYPE_ANALYSIS)
                    .scopeId(analysisId)
                    .ruleId(rule.getId())
                    .ruleType(RuleType.ATOMIC)
                    .enabled(Objects.nonNull(o.getEnabled()) ? o.getEnabled() : true)
                    .thresholdOverride(o.getThreshold())
                    .warningOverride(o.getWarningThreshold())
                    .criticalOverride(o.getCriticalThreshold())
                    .build();
            selections.add(sel);
        }
        ruleSelectionRepository.saveAll(selections);
    }
}
