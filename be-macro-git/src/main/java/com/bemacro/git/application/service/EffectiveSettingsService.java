package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.GlobalAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service for computing effective (merged) settings for a DevelopmentAnalysis.
 * Merges global defaults with analysis-specific overrides.
 *
 * @author Omer Karabas
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EffectiveSettingsService {

    private final GlobalAnalysisSettingsRepository globalRepository;
    private final DevelopmentAnalysisRepository analysisRepository;

    /**
     * Gets effective settings for a DevelopmentAnalysis.
     * Merges global defaults with analysis-specific overrides.
     *
     * @param analysisId the analysis ID
     * @return effective merged settings
     */
    @Transactional(readOnly = true)
    public EffectiveAnalysisSettings getEffectiveSettings(UUID analysisId) {
        GlobalAnalysisSettings global = globalRepository.getOrCreateDefault();

        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

        return EffectiveAnalysisSettings.merge(
                global,
                analysis.getSettings(),
                analysis.getSchedulerConfig());
    }

    /**
     * Gets effective settings from global only (for preview before analysis
     * creation).
     */
    @Transactional(readOnly = true)
    public EffectiveAnalysisSettings getGlobalEffectiveSettings() {
        GlobalAnalysisSettings global = globalRepository.getOrCreateDefault();
        return EffectiveAnalysisSettings.fromGlobal(global);
    }

    /**
     * Gets global settings for default usage.
     */
    @Transactional(readOnly = true)
    public GlobalAnalysisSettings getGlobalDefaults() {
        return globalRepository.getOrCreateDefault();
    }
}
