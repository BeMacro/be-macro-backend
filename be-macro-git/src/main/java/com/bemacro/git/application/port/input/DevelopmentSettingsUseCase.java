package com.bemacro.git.application.port.input;

import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.scheduler.presentation.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.presentation.request.UpdateSchedulerSettingsRequest;
import com.bemacro.settings.model.command.UpdateGlobalDevelopmentSettingsCommand;

/**
 * Use Case for managing global development analysis settings.
 *
 * @author Omer Karabas
 */
public interface DevelopmentSettingsUseCase {

    /**
     * Gets current global settings, creating defaults if not exists.
     */
    GlobalDevelopmentAnalysisSettings getGlobalSettings();

    /**
     * Updates global settings.
     */
    GlobalDevelopmentAnalysisSettings updateGlobalSettings(UpdateGlobalDevelopmentSettingsCommand command);

    /**
     * Resets settings to factory defaults.
     */
    GlobalDevelopmentAnalysisSettings resetToDefaults();

    /**
     * Gets scheduler settings for this scope (development). Same structure for any scope; only the URL path differs.
     */
    SchedulerSettingsDto getSchedulerSettings();

    /**
     * Updates scheduler settings (PATCH-style). Analyses can override these per-analysis when override is allowed.
     */
    SchedulerSettingsDto updateSchedulerSettings(UpdateSchedulerSettingsRequest request);
}
