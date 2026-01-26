package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.GlobalDevelopmentAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.infrastructure.adapter.persistence.repository.GlobalDevelopmentAnalysisSettingsJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GlobalDevelopmentAnalysisSettingsRepositoryAdapter implements GlobalDevelopmentAnalysisSettingsRepository {

    private final GlobalDevelopmentAnalysisSettingsJpaRepository jpaRepository;

    @Override
    public GlobalDevelopmentAnalysisSettings save(GlobalDevelopmentAnalysisSettings settings) {
        return jpaRepository.save(settings);
    }

    @Override
    public Optional<GlobalDevelopmentAnalysisSettings> find() {
        return jpaRepository.findAll().stream().findFirst();
    }

    @Override
    public GlobalDevelopmentAnalysisSettings getOrCreateDefault() {
        return find().orElseGet(() -> save(GlobalDevelopmentAnalysisSettings.createDefault()));
    }
}
