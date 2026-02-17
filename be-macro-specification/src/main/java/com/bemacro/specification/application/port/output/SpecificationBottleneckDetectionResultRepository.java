package com.bemacro.specification.application.port.output;

import com.bemacro.specification.domain.entity.SpecificationBottleneckDetectionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for persisted bottleneck detection results (specification module's own table).
 * Enables historical data and trend analysis.
 *
 * @author Ömer Karabas
 */
public interface SpecificationBottleneckDetectionResultRepository {

    List<SpecificationBottleneckDetectionResult> saveAll(List<SpecificationBottleneckDetectionResult> results);

    void deleteByAnalysisIdAndDateRange(UUID analysisId, Instant rangeStart, Instant rangeEnd);

    List<SpecificationBottleneckDetectionResult> findByAnalysisIdAndDateRange(
            UUID analysisId, Instant rangeStart, Instant rangeEnd);

    void deleteByAnalysisId(UUID analysisId);
}
