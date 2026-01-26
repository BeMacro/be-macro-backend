package com.bemacro.settings.application.port.output;

import com.bemacro.settings.domain.entity.TimezoneSettings;

import java.util.Optional;

public interface TimezoneSettingsRepository {
    Optional<TimezoneSettings> findFirst();
    TimezoneSettings save(TimezoneSettings settings);
}
