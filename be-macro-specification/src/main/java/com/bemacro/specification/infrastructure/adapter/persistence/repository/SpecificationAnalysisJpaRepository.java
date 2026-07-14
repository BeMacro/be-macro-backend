package com.bemacro.specification.infrastructure.adapter.persistence.repository;

import com.bemacro.specification.infrastructure.adapter.persistence.entity.SpecificationAnalysisJpaEntity;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SpecificationAnalysisJpaRepository extends JpaRepository<SpecificationAnalysisJpaEntity, UUID> {

    List<SpecificationAnalysisJpaEntity> findByDatasourceId(UUID datasourceId);

    List<SpecificationAnalysisJpaEntity> findByStatus(AnalysisStatus status);

    List<SpecificationAnalysisJpaEntity> findByPlatform(AnalysisPlatform platform);

    List<SpecificationAnalysisJpaEntity> findByDatasourceIdAndStatus(UUID datasourceId, AnalysisStatus status);

    @Query("SELECT a FROM SpecificationAnalysisJpaEntity a WHERE " +
            "a.schedulerConfig.enabled = true AND " +
            "a.status NOT IN ('PAUSED', 'DISABLED', 'RUNNING') AND " +
            "(a.nextSyncAt IS NULL OR a.nextSyncAt <= :now)")
    List<SpecificationAnalysisJpaEntity> findAnalysesDueForSync(@Param("now") Instant now);

    long countByStatus(AnalysisStatus status);

    boolean existsByDatasourceIdAndProjectKey(UUID datasourceId, String projectKey);

    @Query("SELECT a FROM SpecificationAnalysisJpaEntity a WHERE " +
            "a.schedulerConfig.enabled = true AND " +
            "a.status NOT IN ('PAUSED', 'DISABLED', 'RUNNING') AND " +
            "a.lastReanalysisAt IS NOT NULL AND " +
            "a.lastReanalysisAt <= :threshold")
    List<SpecificationAnalysisJpaEntity> findAnalysesDueForReanalysis(@Param("threshold") Instant threshold);
}
