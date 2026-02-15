package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.BottleneckDetectionResultJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface BottleneckDetectionResultJpaRepository extends JpaRepository<BottleneckDetectionResultJpaEntity, UUID> {

    void deleteByDevelopmentAnalysisIdAndDateRangeStartAndDateRangeEnd(
            UUID developmentAnalysisId, Instant dateRangeStart, Instant dateRangeEnd);

    /**
     * Find results where the stored date range overlaps with the requested range.
     * Overlap condition: stored.start <= requested.end AND stored.end >= requested.start
     */
    @Query("SELECT e FROM BottleneckDetectionResultJpaEntity e " +
           "WHERE e.developmentAnalysisId = :analysisId " +
           "AND e.dateRangeStart <= :rangeEnd " +
           "AND e.dateRangeEnd >= :rangeStart")
    List<BottleneckDetectionResultJpaEntity> findByDevelopmentAnalysisIdAndDateRangeOverlap(
            @Param("analysisId") UUID developmentAnalysisId,
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd);

    /**
     * @deprecated Use findByDevelopmentAnalysisIdAndDateRangeOverlap instead for flexible range queries
     */
    @Deprecated
    List<BottleneckDetectionResultJpaEntity> findByDevelopmentAnalysisIdAndDateRangeStartAndDateRangeEnd(
            UUID developmentAnalysisId, Instant dateRangeStart, Instant dateRangeEnd);

    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);
}
