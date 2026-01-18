package com.bemacro.git.domain.valueobject;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import com.bemacro.git.domain.entity.SchedulerConfig;
import lombok.Builder;

/**
 * Effective (merged) settings for a DevelopmentAnalysis.
 * Result of merging GlobalAnalysisSettings with DevelopmentAnalysis overrides.
 *
 * This is an immutable value object used at runtime for metric calculations.
 *
 * @author Omer Karabas
 */
@Builder
public record EffectiveAnalysisSettings(
                // Thresholds
                int legacyThresholdDays,
                int churnThresholdDays,
                int largePrLines,
                int reviewTimeTargetHours,

                // Multipliers
                double churnMultiplier,
                double newWorkMultiplier,
                double refactorMultiplier,
                double additionMultiplier,
                double deletionMultiplier,

                // Scheduler
                int fetchIntervalMinutes,
                int reanalysisIntervalHours,
                int initialSyncDays,
                boolean schedulerEnabled,
                int maxRetries,
                long retryDelayMs,

                // Analysis
                int maxCommitsPerRun,
                int batchSize,
                int maxFileSizeMb) {

        /**
         * Merges global settings with analysis-specific overrides.
         * Override values take precedence when non-null.
         *
         * @param global    global default settings
         * @param settings  analysis-specific settings (can be null)
         * @param scheduler scheduler config (can be null)
         * @return merged effective settings
         */
        public static EffectiveAnalysisSettings merge(
                        GlobalAnalysisSettings global,
                        AnalysisSettings settings,
                        SchedulerConfig scheduler) {

                return EffectiveAnalysisSettings.builder()
                                // Thresholds - override if set, else global
                                .legacyThresholdDays(
                                                settings != null && settings.getLegacyThresholdDays() != null
                                                                ? settings.getLegacyThresholdDays()
                                                                : global.getLegacyThresholdDays())
                                .churnThresholdDays(
                                                settings != null && settings.getChurnThresholdDays() != null
                                                                ? settings.getChurnThresholdDays()
                                                                : global.getChurnThresholdDays())
                                .largePrLines(
                                                settings != null && settings.getLargePrLines() != null
                                                                ? settings.getLargePrLines()
                                                                : global.getLargePrLines())
                                .reviewTimeTargetHours(
                                                settings != null && settings.getReviewTimeTargetHours() != null
                                                                ? settings.getReviewTimeTargetHours()
                                                                : global.getReviewTimeTargetHours())

                                // Multipliers - override if set, else global
                                .churnMultiplier(
                                                settings != null && settings.getChurnMultiplier() != null
                                                                ? settings.getChurnMultiplier()
                                                                : global.getChurnMultiplier())
                                .newWorkMultiplier(
                                                settings != null && settings.getNewWorkMultiplier() != null
                                                                ? settings.getNewWorkMultiplier()
                                                                : global.getNewWorkMultiplier())
                                .refactorMultiplier(
                                                settings != null && settings.getRefactorMultiplier() != null
                                                                ? settings.getRefactorMultiplier()
                                                                : global.getRefactorMultiplier())
                                .additionMultiplier(
                                                settings != null && settings.getAdditionMultiplier() != null
                                                                ? settings.getAdditionMultiplier()
                                                                : global.getAdditionMultiplier())
                                .deletionMultiplier(
                                                settings != null && settings.getDeletionMultiplier() != null
                                                                ? settings.getDeletionMultiplier()
                                                                : global.getDeletionMultiplier())

                                // Scheduler - override if set, else global
                                .fetchIntervalMinutes(
                                                scheduler != null && scheduler.getFetchIntervalMinutes() != null
                                                                ? scheduler.getFetchIntervalMinutes()
                                                                : global.getFetchIntervalMinutes())
                                .reanalysisIntervalHours(
                                                scheduler != null && scheduler.getReanalysisIntervalHours() != null
                                                                ? scheduler.getReanalysisIntervalHours()
                                                                : global.getReanalysisIntervalHours())
                                .initialSyncDays(
                                                scheduler != null && scheduler.getInitialSyncDays() != null
                                                                ? scheduler.getInitialSyncDays()
                                                                : global.getInitialSyncDays())
                                .schedulerEnabled(
                                                scheduler != null && scheduler.getSchedulerEnabled() != null
                                                                ? scheduler.getSchedulerEnabled()
                                                                : global.isSchedulerEnabledDefault())
                                .maxRetries(
                                                scheduler != null && scheduler.getMaxRetries() != null
                                                                ? scheduler.getMaxRetries()
                                                                : global.getMaxRetries())
                                .retryDelayMs(
                                                scheduler != null && scheduler.getRetryDelayMs() != null
                                                                ? scheduler.getRetryDelayMs()
                                                                : global.getRetryDelayMs())

                                // Analysis - always from global
                                .maxCommitsPerRun(global.getMaxCommitsPerRun())
                                .batchSize(global.getBatchSize())
                                .maxFileSizeMb(global.getMaxFileSizeMb())

                                .build();
        }

        /**
         * Creates from global settings only (no overrides).
         */
        public static EffectiveAnalysisSettings fromGlobal(GlobalAnalysisSettings global) {
                return merge(global, null, null);
        }
}
