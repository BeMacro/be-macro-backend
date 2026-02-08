package com.bemacro.scheduler.infrastructure.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Auto-configuration for the scheduler module.
 * Enables scheduling; {@link com.bemacro.scheduler.application.service.AnalysisSchedulerRunner}
 * is registered via component scan and discovers all {@link com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider} beans.
 *
 * @author Omer Karabas
 */
@Configuration
@EnableScheduling
@ComponentScan(basePackages = "com.bemacro.scheduler")
public class SchedulerAutoConfiguration {
}
