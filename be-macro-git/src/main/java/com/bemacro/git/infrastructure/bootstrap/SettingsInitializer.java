package com.bemacro.git.infrastructure.bootstrap;

import com.bemacro.git.application.port.output.GlobalDevelopmentAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bootstrapper to ensure global development settings exist on startup.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SettingsInitializer implements CommandLineRunner {

    private final GlobalDevelopmentAnalysisSettingsRepository repository;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Checking for global development settings...");

        if (repository.find().isEmpty()) {
            log.info("No global development settings found. Initializing defaults.");
            GlobalDevelopmentAnalysisSettings defaults = GlobalDevelopmentAnalysisSettings.createDefault();
            defaults.setUpdatedBy("system-init");
            repository.save(defaults);
            log.info("Global development settings initialized successfully.");
        } else {
            log.info("Global development settings already exist.");
        }
    }
}
