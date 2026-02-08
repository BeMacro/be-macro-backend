package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.domain.valueobject.RuleOverride;

import java.util.List;
import java.util.UUID;

/**
 * Port for loading/saving per-analysis rule overrides.
 * analysisId refers to the implementing module's analysis entity (e.g. DevelopmentAnalysis.id).
 */
public interface RuleOverrideRepository {

    /**
     * Load all overrides for an analysis.
     */
    List<RuleOverride> findByAnalysisId(UUID analysisId);

    /**
     * Replace overrides for an analysis (delete existing, save new).
     */
    void saveOverrides(UUID analysisId, List<RuleOverride> overrides);
}
