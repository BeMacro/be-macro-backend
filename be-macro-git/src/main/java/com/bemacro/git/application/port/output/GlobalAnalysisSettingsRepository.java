package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.GlobalAnalysisSettings;

import java.util.Optional;

/**
 * Repository interface for GlobalAnalysisSettings.
 * This is a singleton table - only one row should exist.
 *
 * @author Omer Karabas
 */
public interface GlobalAnalysisSettingsRepository {

    /**
     * Saves or updates global settings.
     */
    GlobalAnalysisSettings save(GlobalAnalysisSettings settings);

    /**
     * Finds the global settings (singleton).
     * Returns empty if not initialized.
     */
    Optional<GlobalAnalysisSettings> find();

    /**
     * Gets global settings, creating default if not exists.
     */
    GlobalAnalysisSettings getOrCreateDefault();

    /**
     * Checks if global settings exist.
     */
    boolean exists();
}
