package com.bemacro.specification.infrastructure.repository;

import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for SpecificationAnalysis entities.
 */
@Repository
public interface SpecificationAnalysisRepository extends JpaRepository<SpecificationAnalysis, UUID> {

    /**
     * Find all analyses for a specific datasource.
     */
    List<SpecificationAnalysis> findByDatasourceId(UUID datasourceId);

    /**
     * Find all analyses with a specific status.
     */
    List<SpecificationAnalysis> findByStatus(AnalysisStatus status);

    /**
     * Find all analyses for a specific platform.
     */
    List<SpecificationAnalysis> findByPlatform(AnalysisPlatform platform);

    /**
     * Find analyses by datasource and status.
     */
    List<SpecificationAnalysis> findByDatasourceIdAndStatus(UUID datasourceId, AnalysisStatus status);

    /**
     * Find analyses that need syncing (next sync time has passed and scheduler is enabled).
     */
    @Query("SELECT a FROM SpecificationAnalysis a WHERE " +
            "a.schedulerConfig.enabled = true AND " +
            "a.status NOT IN ('PAUSED', 'DISABLED', 'RUNNING') AND " +
            "(a.nextSyncAt IS NULL OR a.nextSyncAt <= :now)")
    List<SpecificationAnalysis> findAnalysesDueForSync(@Param("now") Instant now);

    /**
     * Count analyses by status.
     */
    long countByStatus(AnalysisStatus status);

    /**
     * Check if an analysis exists for a datasource with the same project key.
     */
    boolean existsByDatasourceIdAndProjectKey(UUID datasourceId, String projectKey);

    /**
     * Find analyses that are due for reanalysis based on the reanalysis interval.
     * An analysis is due when lastReanalysisAt + reanalysisIntervalHours < threshold.
     */
    @Query("SELECT a FROM SpecificationAnalysis a WHERE " +
            "a.schedulerConfig.enabled = true AND " +
            "a.status NOT IN ('PAUSED', 'DISABLED', 'RUNNING') AND " +
            "a.lastReanalysisAt IS NOT NULL AND " +
            "a.lastReanalysisAt <= :threshold")
    List<SpecificationAnalysis> findAnalysesDueForReanalysis(@Param("threshold") Instant threshold);
}
