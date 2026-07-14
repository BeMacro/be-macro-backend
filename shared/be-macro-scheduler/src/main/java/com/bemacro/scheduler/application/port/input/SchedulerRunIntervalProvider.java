package com.bemacro.scheduler.application.port.input;

/**
 * Port for providing the runner interval from the module's scheduler settings.
 * Value comes from the module's global settings entity → scheduler_settings table
 * (e.g. GET /settings/global-development/scheduler → same source).
 *
 * If no bean implements this interface, the runner uses
 * {@code bemacro.scheduler.run-interval-minutes} (default 60).
 *
 * @author Omer Karabas
 */
public interface SchedulerRunIntervalProvider {

    /**
     * How often the runner wakes up to check for due analyses (minutes).
     * E.g. 60 = runner runs every 60 minutes. Single source: module's scheduler settings entity.
     */
    int getRunIntervalMinutes();
}
