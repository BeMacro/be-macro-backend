package com.bemacro.specification.infrastructure.adapter.persistence.adapter;

import com.bemacro.specification.application.port.output.GlobalSpecificationSchedulerSettingsRepository;
import com.bemacro.specification.domain.entity.GlobalSpecificationSchedulerSettings;
import com.bemacro.specification.infrastructure.adapter.persistence.mapper.SpecificationDataAccessMapper;
import com.bemacro.specification.infrastructure.adapter.persistence.repository.GlobalSpecificationSchedulerSettingsJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GlobalSpecificationSchedulerSettingsRepositoryAdapter implements GlobalSpecificationSchedulerSettingsRepository {

    private final GlobalSpecificationSchedulerSettingsJpaRepository jpaRepository;
    private final SpecificationDataAccessMapper mapper;

    @Override
    public List<GlobalSpecificationSchedulerSettings> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public GlobalSpecificationSchedulerSettings save(GlobalSpecificationSchedulerSettings settings) {
        var jpaEntity = mapper.toJpaEntity(settings);
        var saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<GlobalSpecificationSchedulerSettings> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }
}
