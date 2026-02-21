package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraEnvironmentConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DoraEnvironmentConfigJpaRepository extends JpaRepository<DoraEnvironmentConfigJpaEntity, UUID> {

    List<DoraEnvironmentConfigJpaEntity> findByDoraAnalysisId(UUID doraAnalysisId);

    List<DoraEnvironmentConfigJpaEntity> findByDoraAnalysisIdAndIsProductionTrue(UUID doraAnalysisId);

    List<DoraEnvironmentConfigJpaEntity> findByDoraAnalysisIdAndEnabledTrue(UUID doraAnalysisId);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);
}
