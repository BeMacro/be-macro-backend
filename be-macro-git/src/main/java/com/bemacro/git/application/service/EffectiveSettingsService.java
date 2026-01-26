package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.GlobalDevelopmentAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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

    private final GlobalDevelopmentAnalysisSettingsRepository globalRepository;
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
        GlobalDevelopmentAnalysisSettings global = globalRepository.find()
                .orElseThrow(() -> new IllegalStateException("Global development settings not found."));

        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

        return EffectiveAnalysisSettings.merge(
                global,
                analysis.getSettings(),
                analysis.getExclusionConfig(),
                analysis.getSchedulerConfig());
    }

    /**
     * Gets effective settings for a DevelopmentAnalysis entity.
     * Merges global defaults with analysis-specific overrides.
     *
     * @param analysis the analysis entity
     * @return effective merged settings
     */
    @Transactional(readOnly = true)
    public EffectiveAnalysisSettings getEffectiveSettings(DevelopmentAnalysis analysis) {
        GlobalDevelopmentAnalysisSettings global = globalRepository.find()
                .orElseThrow(() -> new IllegalStateException("Global development settings not found."));

        return EffectiveAnalysisSettings.merge(
                global,
                analysis.getSettings(),
                analysis.getExclusionConfig(),
                analysis.getSchedulerConfig());
    }

    /**
     * Gets effective settings from global only (for preview before analysis
     * creation).
     */
    @Transactional(readOnly = true)
    public EffectiveAnalysisSettings getGlobalEffectiveSettings() {
        GlobalDevelopmentAnalysisSettings global = globalRepository.find()
                .orElseThrow(() -> new IllegalStateException("Global development settings not found."));
        return EffectiveAnalysisSettings.fromGlobal(global);
    }

    /**
     * Gets global settings for default usage.
     */
    @Transactional(readOnly = true)
    public GlobalDevelopmentAnalysisSettings getGlobalDefaults() {
        return globalRepository.find()
                .orElseThrow(() -> new IllegalStateException("Global development settings not found."));
    }

    /**
     * Gets effective exclusion config for a datasource.
     * First tries to find associated DevelopmentAnalysis, falls back to global defaults.
     *
     * @param datasourceId the datasource ID
     * @return effective exclusion config
     */
    @Transactional(readOnly = true)
    public com.bemacro.git.domain.entity.ExclusionConfig getEffectiveExclusionConfig(UUID datasourceId) {
        GlobalDevelopmentAnalysisSettings global = globalRepository.find()
                .orElseThrow(() -> new IllegalStateException("Global development settings not found."));
        
        // Try to find analysis by datasource ID (take first if multiple exist)
        List<com.bemacro.git.domain.entity.DevelopmentAnalysis> analyses = 
                analysisRepository.findByDatasourceId(datasourceId);
        
        if (analyses.isEmpty()) {
            return global.toExclusionConfig();
        }
        
        return java.util.Optional.ofNullable(analyses.get(0))
                .map(analysis -> {
                    // Merge analysis-specific exclusion with global defaults
                    com.bemacro.git.domain.entity.ExclusionConfig analysisConfig = analysis.getExclusionConfig();
                    if (analysisConfig == null || !analysisConfig.hasOverrides()) {
                        return global.toExclusionConfig();
                    }
                    return mergeExclusionConfigs(global.toExclusionConfig(), analysisConfig);
                })
                .orElse(global.toExclusionConfig());
    }

    /**
     * Merges two exclusion configs, preferring non-null values from override.
     */
    private com.bemacro.git.domain.entity.ExclusionConfig mergeExclusionConfigs(
            com.bemacro.git.domain.entity.ExclusionConfig base,
            com.bemacro.git.domain.entity.ExclusionConfig override) {
        return com.bemacro.git.domain.entity.ExclusionConfig.builder()
                .excludedExtensions(override.getExcludedExtensions() != null 
                        ? override.getExcludedExtensions() : base.getExcludedExtensions())
                .excludedPaths(override.getExcludedPaths() != null 
                        ? override.getExcludedPaths() : base.getExcludedPaths())
                .maxFileSizeKb(override.getMaxFileSizeKb() != null 
                        ? override.getMaxFileSizeKb() : base.getMaxFileSizeKb())
                .maxLinesPerFile(override.getMaxLinesPerFile() != null 
                        ? override.getMaxLinesPerFile() : base.getMaxLinesPerFile())
                .excludeMergeCommits(override.getExcludeMergeCommits() != null 
                        ? override.getExcludeMergeCommits() : base.getExcludeMergeCommits())
                .excludeBotCommits(override.getExcludeBotCommits() != null 
                        ? override.getExcludeBotCommits() : base.getExcludeBotCommits())
                .botPatterns(override.getBotPatterns() != null 
                        ? override.getBotPatterns() : base.getBotPatterns())
                .build();
    }
}
