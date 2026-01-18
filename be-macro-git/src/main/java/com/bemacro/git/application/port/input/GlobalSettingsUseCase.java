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
            Integer legacyThresholdDays,
            Integer churnThresholdDays,
            Integer largePrLines,
            Integer reviewTimeTargetHours,
            Double churnMultiplier,
            Double newWorkMultiplier,
            Double refactorMultiplier,
            Double additionMultiplier,
            Double deletionMultiplier,
            Integer fetchIntervalMinutes,
            Integer reanalysisIntervalHours,
            Integer initialSyncDays,
            Integer maxRetries,
            Long retryDelayMs,
            Boolean schedulerEnabledDefault,
            Integer maxCommitsPerRun,
            Integer batchSize,
            Integer maxFileSizeMb,
            String updatedBy) {
    }
}
