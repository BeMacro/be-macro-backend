package com.bemacro.git.domain.entity;

import com.bemacro.bottleneck.domain.entity.BaseBottleneckDetectionResult;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

/**
 * Persisted result of rule-based bottleneck detection for a development analysis.
 * Stored in git module's own DB; extends the shared base entity from bottleneck-core.
 *
 * <p>Note: Uses 'developmentAnalysisId' field name for backward compatibility,
 * but maps to 'analysisId' in the base class.</p>
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class BottleneckDetectionResult extends BaseBottleneckDetectionResult {

    public UUID getDevelopmentAnalysisId() {
        return getAnalysisId();
    }

    public void setDevelopmentAnalysisId(UUID developmentAnalysisId) {
        setAnalysisId(developmentAnalysisId);
    }
}
