package com.bemacro.git.application.port.input;

import com.bemacro.git.domain.entity.GlobalAnalysisSettings;

/**
 * Use Case for managing global analysis settings.
 *
 * @author Omer Karabas
 */
public interface GlobalSettingsUseCase {

    /**
     * Gets current global settings, creating defaults if not exists.
     */
    GlobalAnalysisSettings getGlobalSettings();

    /**
     * Updates global settings.
     */
    GlobalAnalysisSettings updateGlobalSettings(UpdateGlobalSettingsCommand command);

    /**
     * Resets settings to factory defaults.
     */
    GlobalAnalysisSettings resetToDefaults();

    /**
     * Command for updating settings.
     */
    @lombok.Builder
    record UpdateGlobalSettingsCommand(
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

            // Audit
            String updatedBy) {
    }
}
