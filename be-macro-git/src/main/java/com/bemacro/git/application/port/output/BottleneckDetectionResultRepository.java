package com.bemacro.git.application.port.output;

import com.bemacro.bottleneck.application.port.output.BottleneckResultRepository;
import com.bemacro.git.domain.entity.BottleneckDetectionResult;

/**
 * Repository for persisted rule-based bottleneck detection results (git module's own table).
 * Extends the shared generic interface from bottleneck-core.
 */
public interface BottleneckDetectionResultRepository extends BottleneckResultRepository<BottleneckDetectionResult> {
}
