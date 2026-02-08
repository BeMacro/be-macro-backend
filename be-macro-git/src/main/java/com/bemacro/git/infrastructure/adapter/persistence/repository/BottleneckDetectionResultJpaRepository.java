package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.BottleneckDetectionResultJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface BottleneckDetectionResultJpaRepository extends JpaRepository<BottleneckDetectionResultJpaEntity, UUID> {

    void deleteByDevelopmentAnalysisIdAndDateRangeStartAndDateRangeEnd(
            UUID developmentAnalysisId, Instant dateRangeStart, Instant dateRangeEnd);

    List<BottleneckDetectionResultJpaEntity> findByDevelopmentAnalysisIdAndDateRangeStartAndDateRangeEnd(
            UUID developmentAnalysisId, Instant dateRangeStart, Instant dateRangeEnd);

    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);
}
