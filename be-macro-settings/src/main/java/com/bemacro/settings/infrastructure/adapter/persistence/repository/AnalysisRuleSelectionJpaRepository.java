package com.bemacro.settings.infrastructure.adapter.persistence.repository;

import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.valueobject.RuleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AnalysisRuleSelectionJpaRepository extends JpaRepository<AnalysisRuleSelection, UUID> {

    List<AnalysisRuleSelection> findByAnalysisId(UUID analysisId);

    List<AnalysisRuleSelection> findByAnalysisIdAndEnabled(UUID analysisId, boolean enabled);

    Optional<AnalysisRuleSelection> findByAnalysisIdAndRuleIdAndRuleType(
            UUID analysisId, UUID ruleId, RuleType ruleType);

    @Modifying
    @Transactional
    void deleteByAnalysisId(UUID analysisId);

    long countByAnalysisId(UUID analysisId);
}
