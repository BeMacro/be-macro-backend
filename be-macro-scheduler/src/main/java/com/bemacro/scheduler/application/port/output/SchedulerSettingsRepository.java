package com.bemacro.scheduler.application.port.output;

import com.bemacro.scheduler.presentation.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.presentation.request.UpdateSchedulerSettingsRequest;

import java.util.Optional;

/**
 * Port for persisting and loading global scheduler settings.
 * Implementing module (e.g. git, specification, be-macro-kit) holds the data in its own DB;
 * each module implements this port and maps to its own entity/table (e.g. scheduler_settings).
 *
 * @author Omer Karabas
 */
public interface SchedulerSettingsRepository {

    /**
     * Load global scheduler settings for this scope.
     * The implementing module serves one scope (e.g. "development"); use @Qualifier when multiple modules provide a bean.
     */
    Optional<SchedulerSettingsDto> find();

    /**
     * Save or update global scheduler settings (PATCH-style: only non-null fields applied).
     * Returns the resulting DTO after save.
     */
    SchedulerSettingsDto save(UpdateSchedulerSettingsRequest request);
}
