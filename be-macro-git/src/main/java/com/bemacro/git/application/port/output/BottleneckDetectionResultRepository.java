package com.bemacro.git.application.port.output;

import com.bemacro.bottleneck.application.port.output.BottleneckResultRepository;
import com.bemacro.git.domain.entity.BottleneckDetectionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for persisted rule-based bottleneck detection results (git module's own table).
 * Extends the shared generic interface from bottleneck-core.
 *
 * <p>Provides aliases using 'developmentAnalysisId' naming for backward compatibility
 * with existing service code.</p>
 */
public interface BottleneckDetectionResultRepository extends BottleneckResultRepository<BottleneckDetectionResult> {

    /**
     * Alias for {@link #deleteByAnalysisId(UUID)} using git module naming convention.
     */
    default void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId) {
        deleteByAnalysisId(developmentAnalysisId);
    }

    /**
     * Alias for {@link #findByAnalysisIdAndDateRange(UUID, Instant, Instant)} using git module naming convention.
     */
    default List<BottleneckDetectionResult> findByDevelopmentAnalysisIdAndDateRange(
            UUID developmentAnalysisId, Instant rangeStart, Instant rangeEnd) {
        return findByAnalysisIdAndDateRange(developmentAnalysisId, rangeStart, rangeEnd);
    }

    /**
     * Alias for {@link #deleteByAnalysisIdAndDateRange(UUID, Instant, Instant)} using git module naming convention.
     */
    default void deleteByDevelopmentAnalysisIdAndDateRange(
            UUID developmentAnalysisId, Instant rangeStart, Instant rangeEnd) {
        deleteByAnalysisIdAndDateRange(developmentAnalysisId, rangeStart, rangeEnd);
    }
}
