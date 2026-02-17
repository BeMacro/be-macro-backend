package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.domain.entity.BaseBottleneckDetectionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Generic repository interface for bottleneck detection results.
 * Each module implements this interface for their specific entity type.
 *
 * <p>This follows the Hexagonal Architecture pattern where the core module
 * defines the port (interface) and modules provide the adapter (implementation).</p>
 *
 * <p>Example implementation:
 * <pre>
 * public class GitBottleneckResultRepository 
 *     implements BottleneckResultRepository&lt;GitBottleneckDetectionResult&gt; {
 *     // implementation using JPA repository
 * }
 * </pre>
 * </p>
 *
 * @param <T> the specific bottleneck detection result type extending BaseBottleneckDetectionResult
 * @author be-macro team
 */
public interface BottleneckResultRepository<T extends BaseBottleneckDetectionResult> {

    List<T> saveAll(List<T> results);

    void deleteByAnalysisIdAndDateRange(UUID analysisId, Instant rangeStart, Instant rangeEnd);

    List<T> findByAnalysisIdAndDateRange(UUID analysisId, Instant rangeStart, Instant rangeEnd);

    void deleteByAnalysisId(UUID analysisId);
}
