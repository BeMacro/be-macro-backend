package com.bemacro.specification.application.port.output;

import com.bemacro.bottleneck.application.port.output.BottleneckResultRepository;
import com.bemacro.specification.domain.entity.SpecificationBottleneckDetectionResult;

/**
 * Repository for persisted bottleneck detection results (specification module's own table).
 * Extends the shared generic interface from bottleneck-core.
 *
 * @author Ömer Karabas
 */
public interface SpecificationBottleneckDetectionResultRepository extends BottleneckResultRepository<SpecificationBottleneckDetectionResult> {
}
