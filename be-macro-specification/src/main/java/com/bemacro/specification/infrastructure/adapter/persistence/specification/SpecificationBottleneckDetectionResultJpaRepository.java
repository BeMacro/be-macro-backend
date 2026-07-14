package com.bemacro.specification.infrastructure.adapter.persistence.specification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * JPA Repository for SpecificationBottleneckDetectionResultJpaEntity.
 *
 * @author Ömer Karabas
 */
public interface SpecificationBottleneckDetectionResultJpaRepository 
        extends JpaRepository<SpecificationBottleneckDetectionResultJpaEntity, UUID> {

    List<SpecificationBottleneckDetectionResultJpaEntity> findByAnalysisIdAndDateRangeStartGreaterThanEqualAndDateRangeEndLessThanEqual(
            UUID analysisId, Instant rangeStart, Instant rangeEnd);

    void deleteByAnalysisIdAndDateRangeStartGreaterThanEqualAndDateRangeEndLessThanEqual(
            UUID analysisId, Instant rangeStart, Instant rangeEnd);

    void deleteByAnalysisId(UUID analysisId);
}
