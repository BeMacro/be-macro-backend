package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraMetricSnapshotJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoraMetricSnapshotJpaRepository extends JpaRepository<DoraMetricSnapshotJpaEntity, UUID> {

    @Query("SELECT s FROM DoraMetricSnapshotJpaEntity s WHERE s.doraAnalysisId = :analysisId " +
           "ORDER BY s.calculatedAt DESC LIMIT 1")
    Optional<DoraMetricSnapshotJpaEntity> findLatestByDoraAnalysisId(@Param("analysisId") UUID analysisId);

    @Query("SELECT s FROM DoraMetricSnapshotJpaEntity s WHERE s.doraAnalysisId = :analysisId " +
           "AND s.periodStart >= :start AND s.periodEnd <= :end ORDER BY s.periodStart")
    List<DoraMetricSnapshotJpaEntity> findByDoraAnalysisIdAndPeriodBetween(
            @Param("analysisId") UUID analysisId,
            @Param("start") Instant start,
            @Param("end") Instant end);

    Optional<DoraMetricSnapshotJpaEntity> findByDoraAnalysisIdAndPeriodStartAndPeriodEnd(
            UUID doraAnalysisId, Instant periodStart, Instant periodEnd);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);
}
