package com.bemacro.settings.infrastructure.adapter.persistence.adapter;

import com.bemacro.settings.application.port.output.WorkScheduleConfigRepository;
import com.bemacro.settings.domain.entity.WorkScheduleConfig;
import com.bemacro.settings.infrastructure.adapter.persistence.mapper.WorkScheduleConfigMapper;
import com.bemacro.settings.infrastructure.adapter.persistence.repository.WorkScheduleConfigJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class WorkScheduleConfigRepositoryAdapter implements WorkScheduleConfigRepository {

    private final WorkScheduleConfigJpaRepository jpaRepository;
    private final WorkScheduleConfigMapper mapper;

    @Override
    public Optional<WorkScheduleConfig> findByContextName(String contextName) {
        return jpaRepository.findByContextName(contextName)
                .map(mapper::toDomain);
    }

    @Override
    public WorkScheduleConfig save(WorkScheduleConfig config) {
        var entity = mapper.toJpaEntity(config);
        var saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }
}
