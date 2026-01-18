package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.GlobalSettingsUseCase;
import com.bemacro.git.application.port.output.GlobalAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for managing global analysis settings.
 *
 * @author Omer Karabas
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GlobalSettingsService implements GlobalSettingsUseCase {

    private final GlobalAnalysisSettingsRepository repository;

    @Override
    @Transactional(readOnly = true)
    public GlobalAnalysisSettings getGlobalSettings() {
        return repository.getOrCreateDefault();
    }

    @Override
    @Transactional
    public GlobalAnalysisSettings updateGlobalSettings(UpdateGlobalSettingsCommand command) {
        log.info("Updating global settings");

        GlobalAnalysisSettings settings = repository.getOrCreateDefault();

        // Update thresholds if provided
        if (command.legacyThresholdDays() != null) {
            settings.setLegacyThresholdDays(command.legacyThresholdDays());
        }
        if (command.churnThresholdDays() != null) {
            settings.setChurnThresholdDays(command.churnThresholdDays());
        }
        if (command.largePrLines() != null) {
            settings.setLargePrLines(command.largePrLines());
        }
        if (command.reviewTimeTargetHours() != null) {
            settings.setReviewTimeTargetHours(command.reviewTimeTargetHours());
        }

        // Update multipliers if provided
        if (command.churnMultiplier() != null) {
            settings.setChurnMultiplier(command.churnMultiplier());
        }
        if (command.newWorkMultiplier() != null) {
            settings.setNewWorkMultiplier(command.newWorkMultiplier());
        }
        if (command.refactorMultiplier() != null) {
            settings.setRefactorMultiplier(command.refactorMultiplier());
        }
        if (command.additionMultiplier() != null) {
            settings.setAdditionMultiplier(command.additionMultiplier());
        }
        if (command.deletionMultiplier() != null) {
            settings.setDeletionMultiplier(command.deletionMultiplier());
        }

        // Update scheduler settings if provided
        if (command.fetchIntervalMinutes() != null) {
            settings.setFetchIntervalMinutes(command.fetchIntervalMinutes());
        }
        if (command.reanalysisIntervalHours() != null) {
            settings.setReanalysisIntervalHours(command.reanalysisIntervalHours());
        }
        if (command.initialSyncDays() != null) {
            settings.setInitialSyncDays(command.initialSyncDays());
        }
        if (command.maxRetries() != null) {
            settings.setMaxRetries(command.maxRetries());
        }
        if (command.retryDelayMs() != null) {
            settings.setRetryDelayMs(command.retryDelayMs());
        }
        if (command.schedulerEnabledDefault() != null) {
            settings.setSchedulerEnabledDefault(command.schedulerEnabledDefault());
        }

        // Update analysis settings if provided
        if (command.maxCommitsPerRun() != null) {
            settings.setMaxCommitsPerRun(command.maxCommitsPerRun());
        }
        if (command.batchSize() != null) {
            settings.setBatchSize(command.batchSize());
        }
        if (command.maxFileSizeMb() != null) {
            settings.setMaxFileSizeMb(command.maxFileSizeMb());
        }

        if (command.updatedBy() != null) {
            settings.setUpdatedBy(command.updatedBy());
        }

        GlobalAnalysisSettings saved = repository.save(settings);
        log.info("Global settings updated successfully");

        return saved;
    }

    @Override
    @Transactional
    public GlobalAnalysisSettings resetToDefaults() {
        log.info("Resetting global settings to defaults");

        GlobalAnalysisSettings current = repository.find().orElse(null);
        GlobalAnalysisSettings defaults = GlobalAnalysisSettings.createDefault();

        if (current != null) {
            defaults.setId(current.getId());
            defaults.setCreatedAt(current.getCreatedAt());
        }

        GlobalAnalysisSettings saved = repository.save(defaults);
        log.info("Global settings reset to defaults");

        return saved;
    }
}
