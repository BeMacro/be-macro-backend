package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for GlobalAnalysisSettings.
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

        // Metadata
        Instant createdAt,
        Instant updatedAt,
        String updatedBy) {

    public static GlobalSettingsDto from(GlobalAnalysisSettings entity) {
        return GlobalSettingsDto.builder()
                .id(entity.getId())
                .churnThresholdDays(entity.getChurnThresholdDays())
                .newWorkMultiplier(entity.getNewWorkMultiplier())
                .refactorMultiplier(entity.getRefactorMultiplier())
                .churnMultiplier(entity.getChurnMultiplier())
                .helpOthersMultiplier(entity.getHelpOthersMultiplier())
                .additionMultiplier(entity.getAdditionMultiplier())
                .deletionMultiplier(entity.getDeletionMultiplier())
                .smallPrLines(entity.getSmallPrLines())
                .mediumPrMaxLines(entity.getMediumPrMaxLines())
                .largePrLines(entity.getLargePrLines())
                .firstReviewTargetHours(entity.getFirstReviewTargetHours())
                .mergeTimeTargetHours(entity.getMergeTimeTargetHours())
                .includeDraftPrsDefault(entity.isIncludeDraftPrsDefault())
                .includeClosedPrsDefault(entity.isIncludeClosedPrsDefault())
                .excludedExtensionsDefault(entity.getExcludedExtensionsDefault())
                .excludedPathsDefault(entity.getExcludedPathsDefault())
                .maxFileSizeKbDefault(entity.getMaxFileSizeKbDefault())
                .maxLinesPerFileDefault(entity.getMaxLinesPerFileDefault())
                .excludeMergeCommitsDefault(entity.isExcludeMergeCommitsDefault())
                .excludeBotCommitsDefault(entity.isExcludeBotCommitsDefault())
                .botPatternsDefault(entity.getBotPatternsDefault())
                .schedulerEnabledDefault(entity.isSchedulerEnabledDefault())
                .fetchIntervalMinutes(entity.getFetchIntervalMinutes())
                .reanalysisIntervalHours(entity.getReanalysisIntervalHours())
                .initialSyncDays(entity.getInitialSyncDays())
                .inactiveThresholdDays(entity.getInactiveThresholdDays())
                .maxRetries(entity.getMaxRetries())
                .retryDelayMs(entity.getRetryDelayMs())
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
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .updatedBy(entity.getUpdatedBy())
                .build();
    }
}
