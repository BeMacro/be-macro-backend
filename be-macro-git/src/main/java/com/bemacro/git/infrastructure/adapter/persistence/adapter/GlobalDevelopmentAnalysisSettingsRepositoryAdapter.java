package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.GlobalDevelopmentAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.GlobalDevelopmentAnalysisSettingsMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.GlobalDevelopmentAnalysisSettingsJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GlobalDevelopmentAnalysisSettingsRepositoryAdapter implements GlobalDevelopmentAnalysisSettingsRepository {

    private final GlobalDevelopmentAnalysisSettingsJpaRepository jpaRepository;
    private final GlobalDevelopmentAnalysisSettingsMapper mapper;

    @Override
    public GlobalDevelopmentAnalysisSettings save(GlobalDevelopmentAnalysisSettings settings) {
        var jpaEntity = mapper.toJpaEntity(settings);
        var saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<GlobalDevelopmentAnalysisSettings> find() {
        return jpaRepository.findAll().stream().findFirst().map(mapper::toDomain);
    }
}
