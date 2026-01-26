package com.bemacro.git.application.port.input;

import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import com.bemacro.settings.model.command.UpdateGlobalSettingsCommand;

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
}
