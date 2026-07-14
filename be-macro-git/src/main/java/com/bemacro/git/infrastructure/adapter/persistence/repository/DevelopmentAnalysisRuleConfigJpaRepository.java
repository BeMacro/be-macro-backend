package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.DevelopmentAnalysisRuleConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * JPA Repository for DevelopmentAnalysisRuleConfig entity.
 */
public interface DevelopmentAnalysisRuleConfigJpaRepository extends JpaRepository<DevelopmentAnalysisRuleConfigJpaEntity, UUID> {
    void deleteByDevelopmentAnalysisId(UUID analysisId);
    
    List<DevelopmentAnalysisRuleConfigJpaEntity> findByDevelopmentAnalysisId(UUID analysisId);
}