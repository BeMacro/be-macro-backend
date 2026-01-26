package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DevelopmentAnalysisRuleConfigJpaRepository extends JpaRepository<DevelopmentAnalysisRuleConfig, UUID> {
    List<DevelopmentAnalysisRuleConfig> findByDevelopmentAnalysisId(UUID analysisId);
    void deleteByDevelopmentAnalysisId(UUID analysisId);
}
