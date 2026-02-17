package com.bemacro.specification.domain.entity;

import com.bemacro.bottleneck.domain.entity.BaseBottleneckDetectionResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Persisted result of bottleneck detection for a specification analysis.
 * Stored in specification module's own DB; extends the shared base entity from bottleneck-core.
 *
 * @author Ömer Karabas
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationBottleneckDetectionResult extends BaseBottleneckDetectionResult {
}
