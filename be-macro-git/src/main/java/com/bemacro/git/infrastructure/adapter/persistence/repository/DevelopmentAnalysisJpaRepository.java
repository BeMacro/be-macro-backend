package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA Repository for DevelopmentAnalysis entity.
 *
 * @author Omer Karabas
 */
@Repository
public interface DevelopmentAnalysisJpaRepository extends JpaRepository<DevelopmentAnalysis, UUID> {

  List<DevelopmentAnalysis> findByDatasourceId(UUID datasourceId);

  List<DevelopmentAnalysis> findByStatus(AnalysisStatus status);

  @Query("SELECT d FROM DevelopmentAnalysis d WHERE d.status != 'DISABLED'")
  List<DevelopmentAnalysis> findAllActive();

  @Query("""
      SELECT d FROM DevelopmentAnalysis d
      WHERE d.status NOT IN ('RUNNING', 'PAUSED', 'DISABLED')
        AND d.schedulerConfig.schedulerEnabled = true
        AND (d.nextSyncAt IS NULL OR d.nextSyncAt <= :now)
      """)
  List<DevelopmentAnalysis> findReadyForSync(@Param("now") Instant now);

  @Query("""
      SELECT d FROM DevelopmentAnalysis d
      WHERE d.status NOT IN ('RUNNING', 'PAUSED', 'DISABLED')
        AND d.schedulerConfig.schedulerEnabled = true
        AND d.lastReanalysisAt IS NOT NULL
        AND d.lastReanalysisAt <= :threshold
      """)
  List<DevelopmentAnalysis> findReadyForReanalysis(@Param("threshold") Instant threshold);

  /**
   * Finds analyses stuck in RUNNING state since before the given threshold.
   * These analyses started running before the threshold time and haven't completed,
   * indicating they are likely stuck (e.g., server restart during sync).
   */
  @Query("""
      SELECT d FROM DevelopmentAnalysis d
      WHERE d.status = 'RUNNING'
        AND (d.lastSyncAt IS NULL OR d.lastSyncAt < :staleThreshold)
      """)
  List<DevelopmentAnalysis> findStaleRunning(@Param("staleThreshold") Instant staleThreshold);

  Optional<DevelopmentAnalysis> findByRepositoryFullName(String repositoryFullName);

  Optional<DevelopmentAnalysis> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

  boolean existsByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

  long countByStatus(AnalysisStatus status);
}
