package com.bemacro.git.infrastructure.config;

import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepositoryRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

/**
 * Registers the development scope scheduler repository with the central scheduler registry.
 * Scheduler REST is then served by be-macro-scheduler's controller under /api/v1/settings/global-development/scheduler.
 *
 * @author Omer Karabas
 */
@Configuration
@RequiredArgsConstructor
public class SchedulerRegistryConfiguration {

    private final SchedulerSettingsRepositoryRegistry registry;
    @Qualifier("development")
    private final SchedulerSettingsRepository developmentSchedulerRepository;

    @PostConstruct
    void registerDevelopmentScope() {
        registry.register("global-development", developmentSchedulerRepository);
    }
}
