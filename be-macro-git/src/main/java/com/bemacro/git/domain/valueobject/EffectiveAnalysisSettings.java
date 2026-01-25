package com.bemacro.git.domain.valueobject;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.ExclusionConfig;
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
                // Core Threshold
                int churnThresholdDays,

                // Work Type Multipliers
                double newWorkMultiplier,
                double refactorMultiplier,
                double churnMultiplier,
                double helpOthersMultiplier,

                // Line Impact Multipliers
                double additionMultiplier,
                double deletionMultiplier,

                // PR Size Thresholds
                int smallPrLines,
                int mediumPrMaxLines,
                int largePrLines,

                // PR Time Targets
                int firstReviewTargetHours,
                int mergeTimeTargetHours,

                // PR Filters
                boolean includeDraftPrs,
                boolean includeClosedPrs,

                // Exclusions
                String excludedExtensions,
                String excludedPaths,
                int maxFileSizeKb,
                int maxLinesPerFile,
                boolean excludeMergeCommits,
                boolean excludeBotCommits,
                String botPatterns,

                // Scheduler
                boolean schedulerEnabled,
                int fetchIntervalMinutes,
                int reanalysisIntervalHours,
                int initialSyncDays,
                int inactiveThresholdDays,
                int maxRetries,
                long retryDelayMs,

                // Analysis Limits
                int maxCommitsPerRun,
                int batchSize) {

        /**
         * Merges global settings with analysis-specific overrides.
         * Override values take precedence when non-null.
         */
        public static EffectiveAnalysisSettings merge(
                        GlobalAnalysisSettings global,
                        AnalysisSettings settings,
                        ExclusionConfig exclusions,
                        SchedulerConfig scheduler) {

                return EffectiveAnalysisSettings.builder()
                                // Core Threshold
                                .churnThresholdDays(
                                                settings != null && settings.getChurnThresholdDays() != null
                                                                ? settings.getChurnThresholdDays()
                                                                : global.getChurnThresholdDays())

                                // Work Type Multipliers
                                .newWorkMultiplier(
                                                settings != null && settings.getNewWorkMultiplier() != null
                                                                ? settings.getNewWorkMultiplier()
                                                                : global.getNewWorkMultiplier())
                                .refactorMultiplier(
                                                settings != null && settings.getRefactorMultiplier() != null
                                                                ? settings.getRefactorMultiplier()
                                                                : global.getRefactorMultiplier())
                                .churnMultiplier(
                                                settings != null && settings.getChurnMultiplier() != null
                                                                ? settings.getChurnMultiplier()
                                                                : global.getChurnMultiplier())
                                .helpOthersMultiplier(
                                                settings != null && settings.getHelpOthersMultiplier() != null
                                                                ? settings.getHelpOthersMultiplier()
                                                                : global.getHelpOthersMultiplier())

                                // Line Impact Multipliers
                                .additionMultiplier(
                                                settings != null && settings.getAdditionMultiplier() != null
                                                                ? settings.getAdditionMultiplier()
                                                                : global.getAdditionMultiplier())
                                .deletionMultiplier(
                                                settings != null && settings.getDeletionMultiplier() != null
                                                                ? settings.getDeletionMultiplier()
                                                                : global.getDeletionMultiplier())

                                // PR Size Thresholds
                                .smallPrLines(
                                                settings != null && settings.getSmallPrLines() != null
                                                                ? settings.getSmallPrLines()
                                                                : global.getSmallPrLines())
                                .mediumPrMaxLines(
                                                settings != null && settings.getMediumPrMaxLines() != null
                                                                ? settings.getMediumPrMaxLines()
                                                                : global.getMediumPrMaxLines())
                                .largePrLines(
                                                settings != null && settings.getLargePrLines() != null
                                                                ? settings.getLargePrLines()
                                                                : global.getLargePrLines())

                                // PR Time Targets
                                .firstReviewTargetHours(
                                                settings != null && settings.getFirstReviewTargetHours() != null
                                                                ? settings.getFirstReviewTargetHours()
                                                                : global.getFirstReviewTargetHours())
                                .mergeTimeTargetHours(
                                                settings != null && settings.getMergeTimeTargetHours() != null
                                                                ? settings.getMergeTimeTargetHours()
                                                                : global.getMergeTimeTargetHours())

                                // PR Filters
                                .includeDraftPrs(
                                                settings != null && settings.getIncludeDraftPrs() != null
                                                                ? settings.getIncludeDraftPrs()
                                                                : global.isIncludeDraftPrsDefault())
                                .includeClosedPrs(
                                                settings != null && settings.getIncludeClosedPrs() != null
                                                                ? settings.getIncludeClosedPrs()
                                                                : global.isIncludeClosedPrsDefault())

                                // Exclusions
                                .excludedExtensions(
                                                exclusions != null && exclusions.getExcludedExtensions() != null
                                                                ? exclusions.getExcludedExtensions()
                                                                : global.getExcludedExtensionsDefault())
                                .excludedPaths(
                                                exclusions != null && exclusions.getExcludedPaths() != null
                                                                ? exclusions.getExcludedPaths()
                                                                : global.getExcludedPathsDefault())
                                .maxFileSizeKb(
                                                exclusions != null && exclusions.getMaxFileSizeKb() != null
                                                                ? exclusions.getMaxFileSizeKb()
                                                                : global.getMaxFileSizeKbDefault())
                                .maxLinesPerFile(
                                                exclusions != null && exclusions.getMaxLinesPerFile() != null
                                                                ? exclusions.getMaxLinesPerFile()
                                                                : global.getMaxLinesPerFileDefault())
                                .excludeMergeCommits(
                                                exclusions != null && exclusions.getExcludeMergeCommits() != null
                                                                ? exclusions.getExcludeMergeCommits()
                                                                : global.isExcludeMergeCommitsDefault())
                                .excludeBotCommits(
                                                exclusions != null && exclusions.getExcludeBotCommits() != null
                                                                ? exclusions.getExcludeBotCommits()
                                                                : global.isExcludeBotCommitsDefault())
                                .botPatterns(
                                                exclusions != null && exclusions.getBotPatterns() != null
                                                                ? exclusions.getBotPatterns()
                                                                : global.getBotPatternsDefault())

                                // Scheduler
                                .schedulerEnabled(
                                                scheduler != null && scheduler.getSchedulerEnabled() != null
                                                                ? scheduler.getSchedulerEnabled()
                                                                : global.isSchedulerEnabledDefault())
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
                                .inactiveThresholdDays(
                                                scheduler != null && scheduler.getInactiveThresholdDays() != null
                                                                ? scheduler.getInactiveThresholdDays()
                                                                : global.getInactiveThresholdDays())
                                .maxRetries(
                                                scheduler != null && scheduler.getMaxRetries() != null
                                                                ? scheduler.getMaxRetries()
                                                                : global.getMaxRetries())
                                .retryDelayMs(
                                                scheduler != null && scheduler.getRetryDelayMs() != null
                                                                ? scheduler.getRetryDelayMs()
                                                                : global.getRetryDelayMs())

                                // Analysis Limits - always from global
                                .maxCommitsPerRun(global.getMaxCommitsPerRun())
                                .batchSize(global.getBatchSize())

                                .build();
        }

        /**
         * Creates from global settings only (no overrides).
         */
        public static EffectiveAnalysisSettings fromGlobal(GlobalAnalysisSettings global) {
                return merge(global, null, null, null);
        }
}
