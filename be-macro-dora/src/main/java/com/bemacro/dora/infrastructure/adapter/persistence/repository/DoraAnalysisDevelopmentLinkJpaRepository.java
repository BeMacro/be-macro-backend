package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraAnalysisDevelopmentLinkJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DoraAnalysisDevelopmentLinkJpaRepository extends JpaRepository<DoraAnalysisDevelopmentLinkJpaEntity, UUID> {

    List<DoraAnalysisDevelopmentLinkJpaEntity> findByDoraAnalysisId(UUID doraAnalysisId);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);

    void deleteByDoraAnalysisIdAndDevelopmentAnalysisId(UUID doraAnalysisId, UUID developmentAnalysisId);
}
