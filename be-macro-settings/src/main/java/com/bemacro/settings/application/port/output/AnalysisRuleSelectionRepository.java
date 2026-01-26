package com.bemacro.settings.application.port.output;

import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.valueobject.RuleType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository port for AnalysisRuleSelection persistence.
 */
public interface AnalysisRuleSelectionRepository {

    AnalysisRuleSelection save(AnalysisRuleSelection selection);

    List<AnalysisRuleSelection> saveAll(List<AnalysisRuleSelection> selections);

    Optional<AnalysisRuleSelection> findById(UUID id);

    List<AnalysisRuleSelection> findByAnalysisId(UUID analysisId);

    List<AnalysisRuleSelection> findByAnalysisIdAndEnabled(UUID analysisId, boolean enabled);

    Optional<AnalysisRuleSelection> findByAnalysisIdAndRuleIdAndRuleType(
            UUID analysisId, UUID ruleId, RuleType ruleType);

    void deleteByAnalysisId(UUID analysisId);

    void deleteById(UUID id);

    long countByAnalysisId(UUID analysisId);
}
