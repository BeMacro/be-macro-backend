package com.bemacro.git.infrastructure.adapter.persistence;

import com.bemacro.git.application.port.output.GlobalAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import com.bemacro.git.infrastructure.adapter.persistence.repository.GlobalAnalysisSettingsJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Adapter implementation for GlobalAnalysisSettingsRepository.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GlobalAnalysisSettingsRepositoryAdapter implements GlobalAnalysisSettingsRepository {

    private final GlobalAnalysisSettingsJpaRepository jpaRepository;

    @Override
    public GlobalAnalysisSettings save(GlobalAnalysisSettings settings) {
        return jpaRepository.save(settings);
    }

    @Override
    public Optional<GlobalAnalysisSettings> find() {
        return jpaRepository.findSingleton();
    }

    @Override
    @Transactional
    public GlobalAnalysisSettings getOrCreateDefault() {
        return jpaRepository.findSingleton()
                .orElseGet(() -> {
                    log.info("Creating default global analysis settings");
                    return jpaRepository.save(GlobalAnalysisSettings.createDefault());
                });
    }

    @Override
    public boolean exists() {
        return jpaRepository.countRows() > 0;
    }
}
