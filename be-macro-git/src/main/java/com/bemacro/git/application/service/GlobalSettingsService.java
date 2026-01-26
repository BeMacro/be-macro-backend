package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.GlobalSettingsUseCase;
import com.bemacro.git.application.port.output.GlobalAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import com.bemacro.settings.model.command.UpdateGlobalSettingsCommand;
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

        // Core Threshold
        if (command.churnThresholdDays() != null) {
            settings.setChurnThresholdDays(command.churnThresholdDays());
        }

        // Work Type Multipliers
        if (command.newWorkMultiplier() != null) {
            settings.setNewWorkMultiplier(command.newWorkMultiplier());
        }
        if (command.refactorMultiplier() != null) {
            settings.setRefactorMultiplier(command.refactorMultiplier());
        }
        if (command.churnMultiplier() != null) {
            settings.setChurnMultiplier(command.churnMultiplier());
        }
        if (command.helpOthersMultiplier() != null) {
            settings.setHelpOthersMultiplier(command.helpOthersMultiplier());
        }

        // Line Impact Multipliers
        if (command.additionMultiplier() != null) {
            settings.setAdditionMultiplier(command.additionMultiplier());
        }
        if (command.deletionMultiplier() != null) {
            settings.setDeletionMultiplier(command.deletionMultiplier());
        }

        // PR Size Thresholds
        if (command.smallPrLines() != null) {
            settings.setSmallPrLines(command.smallPrLines());
        }
        if (command.mediumPrMaxLines() != null) {
            settings.setMediumPrMaxLines(command.mediumPrMaxLines());
        }
        if (command.largePrLines() != null) {
            settings.setLargePrLines(command.largePrLines());
        }

        // PR Time Targets
        if (command.firstReviewTargetHours() != null) {
            settings.setFirstReviewTargetHours(command.firstReviewTargetHours());
        }
        if (command.mergeTimeTargetHours() != null) {
            settings.setMergeTimeTargetHours(command.mergeTimeTargetHours());
        }

        // PR Filters
        if (command.includeDraftPrsDefault() != null) {
            settings.setIncludeDraftPrsDefault(command.includeDraftPrsDefault());
        }
        if (command.includeClosedPrsDefault() != null) {
            settings.setIncludeClosedPrsDefault(command.includeClosedPrsDefault());
        }

        // Exclusion Defaults
        if (command.excludedExtensionsDefault() != null) {
            settings.setExcludedExtensionsDefault(command.excludedExtensionsDefault());
        }
        if (command.excludedPathsDefault() != null) {
            settings.setExcludedPathsDefault(command.excludedPathsDefault());
        }
        if (command.maxFileSizeKbDefault() != null) {
            settings.setMaxFileSizeKbDefault(command.maxFileSizeKbDefault());
        }
        if (command.maxLinesPerFileDefault() != null) {
            settings.setMaxLinesPerFileDefault(command.maxLinesPerFileDefault());
        }
        if (command.excludeMergeCommitsDefault() != null) {
            settings.setExcludeMergeCommitsDefault(command.excludeMergeCommitsDefault());
        }
        if (command.excludeBotCommitsDefault() != null) {
            settings.setExcludeBotCommitsDefault(command.excludeBotCommitsDefault());
        }
        if (command.botPatternsDefault() != null) {
            settings.setBotPatternsDefault(command.botPatternsDefault());
        }

        // Scheduler
        if (command.schedulerEnabledDefault() != null) {
            settings.setSchedulerEnabledDefault(command.schedulerEnabledDefault());
        }
        if (command.fetchIntervalMinutes() != null) {
            settings.setFetchIntervalMinutes(command.fetchIntervalMinutes());
        }
        if (command.reanalysisIntervalHours() != null) {
            settings.setReanalysisIntervalHours(command.reanalysisIntervalHours());
        }
        if (command.initialSyncDays() != null) {
            settings.setInitialSyncDays(command.initialSyncDays());
        }
        if (command.inactiveThresholdDays() != null) {
            settings.setInactiveThresholdDays(command.inactiveThresholdDays());
        }
        if (command.maxRetries() != null) {
            settings.setMaxRetries(command.maxRetries());
        }
        if (command.retryDelayMs() != null) {
            settings.setRetryDelayMs(command.retryDelayMs());
        }

        // Analysis Limits
        if (command.maxCommitsPerRun() != null) {
            settings.setMaxCommitsPerRun(command.maxCommitsPerRun());
        }
        if (command.batchSize() != null) {
            settings.setBatchSize(command.batchSize());
        }

        // Override Permissions
        if (command.churnThresholdOverrideAllowed() != null) {
            settings.setChurnThresholdOverrideAllowed(command.churnThresholdOverrideAllowed());
        }
        if (command.workTypeMultipliersOverrideAllowed() != null) {
            settings.setWorkTypeMultipliersOverrideAllowed(command.workTypeMultipliersOverrideAllowed());
        }
        if (command.fileOperationsOverrideAllowed() != null) {
            settings.setFileOperationsOverrideAllowed(command.fileOperationsOverrideAllowed());
        }
        if (command.fileExclusionsOverrideAllowed() != null) {
            settings.setFileExclusionsOverrideAllowed(command.fileExclusionsOverrideAllowed());
        }
        if (command.commitExclusionsOverrideAllowed() != null) {
            settings.setCommitExclusionsOverrideAllowed(command.commitExclusionsOverrideAllowed());
        }
        if (command.prSizeOverrideAllowed() != null) {
            settings.setPrSizeOverrideAllowed(command.prSizeOverrideAllowed());
        }
        if (command.prTimeTargetsOverrideAllowed() != null) {
            settings.setPrTimeTargetsOverrideAllowed(command.prTimeTargetsOverrideAllowed());
        }
        if (command.prFiltersOverrideAllowed() != null) {
            settings.setPrFiltersOverrideAllowed(command.prFiltersOverrideAllowed());
        }
        if (command.schedulerOverrideAllowed() != null) {
            settings.setSchedulerOverrideAllowed(command.schedulerOverrideAllowed());
        }
        if (command.bottleneckRulesOverrideAllowed() != null) {
            settings.setBottleneckRulesOverrideAllowed(command.bottleneckRulesOverrideAllowed());
        }

        // Audit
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
