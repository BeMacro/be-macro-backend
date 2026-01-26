package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for GlobalDevelopmentAnalysisSettings.
 *
 * @author Omer Karabas
 */
@Builder
public record GlobalSettingsDto(
        UUID id,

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
        boolean includeDraftPrsDefault,
        boolean includeClosedPrsDefault,

        // Exclusion Defaults
        String excludedExtensionsDefault,
        String excludedPathsDefault,
        int maxFileSizeKbDefault,
        int maxLinesPerFileDefault,
        boolean excludeMergeCommitsDefault,
        boolean excludeBotCommitsDefault,
        String botPatternsDefault,

        // Scheduler
        boolean schedulerEnabledDefault,
        int fetchIntervalMinutes,
        int reanalysisIntervalHours,
        int initialSyncDays,
        int inactiveThresholdDays,
        int maxRetries,
        long retryDelayMs,

        // Analysis
        int maxCommitsPerRun,
        int batchSize,

        // Override Permissions
        boolean churnThresholdOverrideAllowed,
        boolean workTypeMultipliersOverrideAllowed,
        boolean fileOperationsOverrideAllowed,
        boolean fileExclusionsOverrideAllowed,
        boolean commitExclusionsOverrideAllowed,
        boolean prSizeOverrideAllowed,
        boolean prTimeTargetsOverrideAllowed,
        boolean prFiltersOverrideAllowed,
        boolean schedulerOverrideAllowed,
        boolean bottleneckRulesOverrideAllowed,

        // Metadata
        Instant createdAt,
        Instant updatedAt,
        String updatedBy) {

    public static GlobalSettingsDto from(GlobalDevelopmentAnalysisSettings entity) {
        return GlobalSettingsDto.builder()
                .id(entity.getId())
                .churnThresholdDays(entity.getEfficiencySettings().getChurnThresholdDays())
                .newWorkMultiplier(entity.getEfficiencySettings().getNewWorkMultiplier())
                .refactorMultiplier(entity.getEfficiencySettings().getRefactorMultiplier())
                .churnMultiplier(entity.getEfficiencySettings().getChurnMultiplier())
                .helpOthersMultiplier(entity.getEfficiencySettings().getHelpOthersMultiplier())
                .additionMultiplier(entity.getEfficiencySettings().getAdditionMultiplier())
                .deletionMultiplier(entity.getEfficiencySettings().getDeletionMultiplier())
                .smallPrLines(entity.getPrSettings().getSmallPrLines())
                .mediumPrMaxLines(entity.getPrSettings().getMediumPrMaxLines())
                .largePrLines(entity.getPrSettings().getLargePrLines())
                .firstReviewTargetHours(entity.getPrSettings().getFirstReviewTargetHours())
                .mergeTimeTargetHours(entity.getPrSettings().getMergeTimeTargetHours())
                .includeDraftPrsDefault(entity.getPrSettings().getIncludeDraftPrs())
                .includeClosedPrsDefault(entity.getPrSettings().getIncludeClosedPrs())
                .excludedExtensionsDefault(entity.getExclusionSettings().getExcludedExtensions())
                .excludedPathsDefault(entity.getExclusionSettings().getExcludedPaths())
                .maxFileSizeKbDefault(entity.getExclusionSettings().getMaxFileSizeKb())
                .maxLinesPerFileDefault(entity.getExclusionSettings().getMaxLinesPerFile())
                .excludeMergeCommitsDefault(entity.getExclusionSettings().getExcludeMergeCommits())
                .excludeBotCommitsDefault(entity.getExclusionSettings().getExcludeBotCommits())
                .botPatternsDefault(entity.getExclusionSettings().getBotPatterns())
                .schedulerEnabledDefault(entity.getSchedulerSettings().getSchedulerEnabled())
                .fetchIntervalMinutes(entity.getSchedulerSettings().getFetchIntervalMinutes())
                .reanalysisIntervalHours(entity.getSchedulerSettings().getReanalysisIntervalHours())
                .initialSyncDays(entity.getSchedulerSettings().getInitialSyncDays())
                .inactiveThresholdDays(entity.getSchedulerSettings().getInactiveThresholdDays())
                .maxRetries(entity.getSchedulerSettings().getMaxRetries())
                .retryDelayMs(entity.getSchedulerSettings().getRetryDelayMs())
                .maxCommitsPerRun(entity.getMaxCommitsPerRun())
                .batchSize(entity.getBatchSize())
                .churnThresholdOverrideAllowed(entity.isChurnThresholdOverrideAllowed())
                .workTypeMultipliersOverrideAllowed(entity.isWorkTypeMultipliersOverrideAllowed())
                .fileOperationsOverrideAllowed(entity.isFileOperationsOverrideAllowed())
                .fileExclusionsOverrideAllowed(entity.isFileExclusionsOverrideAllowed())
                .commitExclusionsOverrideAllowed(entity.isCommitExclusionsOverrideAllowed())
                .prSizeOverrideAllowed(entity.isPrSizeOverrideAllowed())
                .prTimeTargetsOverrideAllowed(entity.isPrTimeTargetsOverrideAllowed())
                .prFiltersOverrideAllowed(entity.isPrFiltersOverrideAllowed())
                .schedulerOverrideAllowed(entity.isSchedulerOverrideAllowed())
                .bottleneckRulesOverrideAllowed(entity.isBottleneckRulesOverrideAllowed())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .updatedBy(entity.getUpdatedBy())
                .build();
    }
}
