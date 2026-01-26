package com.bemacro.settings.model.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for GlobalDevelopmentAnalysisSettings.
 *
 * @author Omer Karabas
 */
@Builder
public record GlobalDevelopmentSettingsDto(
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

        // Work Schedule
        String timezone,
        String workDays,
        java.time.LocalTime workStartTime,
        java.time.LocalTime workEndTime,
        java.time.DayOfWeek weekStartDay,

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
        boolean workScheduleOverrideAllowed,

        // Metadata
        Instant createdAt,
        Instant updatedAt,
        String updatedBy) {
}
