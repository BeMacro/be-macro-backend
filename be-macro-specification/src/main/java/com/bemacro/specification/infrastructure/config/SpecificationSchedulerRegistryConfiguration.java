package com.bemacro.specification.infrastructure.config;

import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepositoryRegistry;
import com.bemacro.specification.infrastructure.scheduler.SpecificationSchedulerSettingsRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the specification scope scheduler repository with the central scheduler registry.
 * Scheduler REST is then served by be-macro-scheduler's controller under /api/v1/settings/global-specification/scheduler.
 *
 * @author Omer Karabas
 */
@Configuration
@RequiredArgsConstructor
public class SpecificationSchedulerRegistryConfiguration {

    private final SchedulerSettingsRepositoryRegistry registry;

    @Qualifier("specification")
    private final SchedulerSettingsRepository specificationSchedulerRepository;

    @PostConstruct
    void registerSpecificationScope() {
        registry.register("global-specification", specificationSchedulerRepository);
    }
}
