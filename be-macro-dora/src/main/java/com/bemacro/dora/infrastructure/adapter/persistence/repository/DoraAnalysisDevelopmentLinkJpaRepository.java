package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraAnalysisDevelopmentLinkJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DoraAnalysisDevelopmentLinkJpaRepository extends JpaRepository<DoraAnalysisDevelopmentLinkJpaEntity, UUID> {

    List<DoraAnalysisDevelopmentLinkJpaEntity> findByDoraAnalysisId(UUID doraAnalysisId);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);

    void deleteByDoraAnalysisIdAndDevelopmentAnalysisId(UUID doraAnalysisId, UUID developmentAnalysisId);
}
