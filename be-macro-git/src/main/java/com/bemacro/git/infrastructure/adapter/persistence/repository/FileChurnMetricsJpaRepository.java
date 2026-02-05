package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChurnMetricsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for FileChurnMetricsJpaEntity.
 *
 * @author Ömer Karabaş
 */
@Repository
public interface FileChurnMetricsJpaRepository extends JpaRepository<FileChurnMetricsJpaEntity, UUID> {

    /**
     * Find latest file churn metrics for a specific file in analysis.
     * Returns the most recent metrics with periodEnd after the cutoff.
     */
    Optional<FileChurnMetricsJpaEntity> findFirstByAnalysisIdAndFilePathAndPeriodEndAfterOrderByPeriodEndDesc(
            UUID analysisId,
            String filePath,
            Instant cutoff
    );

    /**
     * Find all file churn metrics for an analysis in a period.
     */
    List<FileChurnMetricsJpaEntity> findByAnalysisIdAndPeriodEndBetween(
            UUID analysisId,
            Instant periodStart,
            Instant periodEnd
    );

    /**
     * Find all file churn metrics for a specific file.
     */
    List<FileChurnMetricsJpaEntity> findByAnalysisIdAndFilePathOrderByPeriodEndDesc(
            UUID analysisId,
            String filePath
    );

    /**
     * Find high-risk files (changeCount >= threshold) in analysis.
     */
    List<FileChurnMetricsJpaEntity> findByAnalysisIdAndChangeCountGreaterThanEqualOrderByChangeCountDesc(
            UUID analysisId,
            int minChangeCount
    );

    /**
     * Find all metrics for an analysis.
     */
    List<FileChurnMetricsJpaEntity> findByAnalysisId(UUID analysisId);

    /**
     * Delete all metrics for an analysis.
     */
    void deleteByAnalysisId(UUID analysisId);

    /**
     * Delete metrics older than cutoff date.
     */
    void deleteByPeriodEndBefore(Instant cutoff);

    /**
     * Count metrics by analysis and risk level.
     */
    long countByAnalysisIdAndRiskLevel(UUID analysisId, String riskLevel);

    /**
     * Find hotspot files in analysis (changeCount >= minChangeCount).
     */
    @Query("""
            SELECT f FROM FileChurnMetricsJpaEntity f
            WHERE f.analysisId = :analysisId
            AND f.periodEnd >= :cutoff
            AND f.changeCount >= :minChangeCount
            ORDER BY f.changeCount DESC
            """)
    List<FileChurnMetricsJpaEntity> findHotspotFiles(
            @Param("analysisId") UUID analysisId,
            @Param("cutoff") Instant cutoff,
            @Param("minChangeCount") int minChangeCount
    );
}
