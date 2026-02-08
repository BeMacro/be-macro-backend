package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.BottleneckDetectionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for persisted rule-based bottleneck detection results (git module's own table).
 */
public interface BottleneckDetectionResultRepository {

    List<BottleneckDetectionResult> saveAll(List<BottleneckDetectionResult> results);

    void deleteByDevelopmentAnalysisIdAndDateRange(UUID developmentAnalysisId, Instant rangeStart, Instant rangeEnd);

    List<BottleneckDetectionResult> findByDevelopmentAnalysisIdAndDateRange(
            UUID developmentAnalysisId, Instant rangeStart, Instant rangeEnd);

    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);
}
