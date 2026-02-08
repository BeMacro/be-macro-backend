package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PrBottleneckJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for PrBottleneckJpaEntity.
 *
 * @author Ömer Karabaş
 */
@Repository
public interface PrBottleneckJpaRepository extends JpaRepository<PrBottleneckJpaEntity, UUID> {

    /**
     * Find all bottlenecks for a specific PR.
     */
    List<PrBottleneckJpaEntity> findByPrId(UUID prId);

    /**
     * Find a specific bottleneck type for a PR.
     */
    Optional<PrBottleneckJpaEntity> findByPrIdAndBottleneckType(UUID prId, String bottleneckType);

    /**
     * Delete a specific bottleneck type for a PR.
     */
    void deleteByPrIdAndBottleneckType(UUID prId, String bottleneckType);

    /**
     * Delete all bottlenecks for a PR.
     */
    void deleteByPrId(UUID prId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("DELETE FROM PrBottleneckJpaEntity b WHERE b.prId IN (SELECT p.id FROM PullRequestJpaEntity p WHERE p.developmentAnalysisId = :analysisId)")
    void deleteByDevelopmentAnalysisId(@Param("analysisId") UUID analysisId);

    /**
     * Find bottlenecks by analysis ID within a date range.
     * Joins with pull_requests table to filter by analysis.
     */
    @Query("""
            SELECT b FROM PrBottleneckJpaEntity b
            INNER JOIN PullRequestJpaEntity pr ON b.prId = pr.id
            WHERE pr.developmentAnalysisId = :analysisId
            AND pr.createdAt BETWEEN :startDate AND :endDate
            ORDER BY b.severity DESC, b.affectedPercentage DESC
            """)
    List<PrBottleneckJpaEntity> findByAnalysisIdAndDateRange(
            @Param("analysisId") UUID analysisId,
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate
    );

}
