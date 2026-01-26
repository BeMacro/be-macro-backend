package com.bemacro.settings.model.command;

import lombok.Builder;

/**
 * Command for updating global development settings.
 */
@Builder
public record UpdateGlobalDevelopmentSettingsCommand(
        // Core Threshold
        Integer churnThresholdDays,

        // Work Type Multipliers
        Double newWorkMultiplier,
        Double refactorMultiplier,
        Double churnMultiplier,
        Double helpOthersMultiplier,

        // Line Impact Multipliers
        Double additionMultiplier,
        Double deletionMultiplier,

        // PR Size Thresholds
        Integer smallPrLines,
        Integer mediumPrMaxLines,
        Integer largePrLines,

        // PR Time Targets
        Integer firstReviewTargetHours,
        Integer mergeTimeTargetHours,

        // PR Filters
        Boolean includeDraftPrsDefault,
        Boolean includeClosedPrsDefault,

        // Exclusion Defaults
        String excludedExtensionsDefault,
        String excludedPathsDefault,
        Integer maxFileSizeKbDefault,
        Integer maxLinesPerFileDefault,
        Boolean excludeMergeCommitsDefault,
        Boolean excludeBotCommitsDefault,
        String botPatternsDefault,

        // Scheduler
        Boolean schedulerEnabledDefault,
        Integer fetchIntervalMinutes,
        Integer reanalysisIntervalHours,
        Integer initialSyncDays,
        Integer inactiveThresholdDays,
        Integer maxRetries,
        Long retryDelayMs,

        // Work Schedule
        String timezone,
        String workDays,
        java.time.LocalTime workStartTime,
        java.time.LocalTime workEndTime,
        java.time.DayOfWeek weekStartDay,

        // Analysis Limits
        Integer maxCommitsPerRun,
        Integer batchSize,

        // Override Permissions
        Boolean churnThresholdOverrideAllowed,
        Boolean workTypeMultipliersOverrideAllowed,
        Boolean fileOperationsOverrideAllowed,
        Boolean fileExclusionsOverrideAllowed,
        Boolean commitExclusionsOverrideAllowed,
        Boolean prSizeOverrideAllowed,
        Boolean prTimeTargetsOverrideAllowed,
        Boolean prFiltersOverrideAllowed,
        Boolean schedulerOverrideAllowed,
        Boolean bottleneckRulesOverrideAllowed,
        Boolean workScheduleOverrideAllowed,

        // Audit
        String updatedBy) {
}
