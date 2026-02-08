package com.bemacro.git.infrastructure.scheduler;

import com.bemacro.git.application.port.input.DevelopmentSettingsUseCase;
import com.bemacro.git.domain.entity.settings.SchedulerSettings;
import com.bemacro.scheduler.application.port.input.SchedulerRunIntervalProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Provides runner interval from Global Development Settings (Settings → Development → Scheduler).
 * Value source: same entity as GET/PUT /api/v1/settings/global-development/scheduler
 * ({@code GlobalDevelopmentAnalysisSettings.schedulerSettings} → {@code scheduler_settings} table).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GlobalSettingsSchedulerRunIntervalProvider implements SchedulerRunIntervalProvider {

    private static final int DEFAULT_RUN_INTERVAL_MINUTES = 60;

    private final DevelopmentSettingsUseCase developmentSettingsUseCase;

    @Override
    public int getRunIntervalMinutes() {
        try {
            SchedulerSettings s = developmentSettingsUseCase.getGlobalSettings().getSchedulerSettings();
            if (s != null) {
                if (s.getRunIntervalMinutes() != null) return Math.max(1, s.getRunIntervalMinutes());
                if (s.getSchedulerCheckIntervalMinutes() != null) return Math.max(1, s.getSchedulerCheckIntervalMinutes());
            }
        } catch (Exception e) {
            log.debug("Could not read global scheduler run interval, using default: {}", e.getMessage());
        }
        return DEFAULT_RUN_INTERVAL_MINUTES;
    }
}
