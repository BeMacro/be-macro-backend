package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraEnvironmentConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DoraEnvironmentConfigJpaRepository extends JpaRepository<DoraEnvironmentConfigJpaEntity, UUID> {

    List<DoraEnvironmentConfigJpaEntity> findByDoraAnalysisId(UUID doraAnalysisId);

    List<DoraEnvironmentConfigJpaEntity> findByDoraAnalysisIdAndIsProductionTrue(UUID doraAnalysisId);

    List<DoraEnvironmentConfigJpaEntity> findByDoraAnalysisIdAndEnabledTrue(UUID doraAnalysisId);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);
}