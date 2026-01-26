package com.bemacro.settings.infrastructure.adapter.persistence.adapter;

import com.bemacro.settings.application.port.output.AnalysisRuleSelectionRepository;
import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.valueobject.RuleType;
import com.bemacro.settings.infrastructure.adapter.persistence.repository.AnalysisRuleSelectionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AnalysisRuleSelectionRepositoryAdapter implements AnalysisRuleSelectionRepository {

    private final AnalysisRuleSelectionJpaRepository jpaRepository;

    @Override
    public AnalysisRuleSelection save(AnalysisRuleSelection selection) {
        return jpaRepository.save(selection);
    }

    @Override
    public List<AnalysisRuleSelection> saveAll(List<AnalysisRuleSelection> selections) {
        return jpaRepository.saveAll(selections);
    }

    @Override
    public Optional<AnalysisRuleSelection> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<AnalysisRuleSelection> findByAnalysisId(UUID analysisId) {
        return jpaRepository.findByAnalysisId(analysisId);
    }

    @Override
    public List<AnalysisRuleSelection> findByAnalysisIdAndEnabled(UUID analysisId, boolean enabled) {
        return jpaRepository.findByAnalysisIdAndEnabled(analysisId, enabled);
    }

    @Override
    public Optional<AnalysisRuleSelection> findByAnalysisIdAndRuleIdAndRuleType(
            UUID analysisId, UUID ruleId, RuleType ruleType) {
        return jpaRepository.findByAnalysisIdAndRuleIdAndRuleType(analysisId, ruleId, ruleType);
    }

    @Override
    public void deleteByAnalysisId(UUID analysisId) {
        jpaRepository.deleteByAnalysisId(analysisId);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public long countByAnalysisId(UUID analysisId) {
        return jpaRepository.countByAnalysisId(analysisId);
    }
}
