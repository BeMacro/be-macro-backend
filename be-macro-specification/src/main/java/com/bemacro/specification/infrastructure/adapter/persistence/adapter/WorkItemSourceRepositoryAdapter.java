package com.bemacro.specification.infrastructure.adapter.persistence.adapter;

import com.bemacro.domain.entity.WorkItemSource;
import com.bemacro.specification.application.port.output.WorkItemSourceRepository;
import com.bemacro.specification.infrastructure.adapter.persistence.mapper.WorkItemSourceMapper;
import com.bemacro.specification.infrastructure.adapter.persistence.repository.WorkItemSourceJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.StreamSupport;

@Component
@RequiredArgsConstructor
public class WorkItemSourceRepositoryAdapter implements WorkItemSourceRepository {

    private final WorkItemSourceJpaRepository jpaRepository;
    private final WorkItemSourceMapper mapper;

    @Override
    public WorkItemSource save(WorkItemSource source) {
        var jpaEntity = mapper.toJpaEntity(source);
        var saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<WorkItemSource> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<WorkItemSource> saveAll(List<WorkItemSource> sources) {
        var saved = jpaRepository.saveAll(mapper.toJpaEntityList(sources));
        return mapper.toDomainList(saved);
    }

    @Override
    public Optional<WorkItemSource> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId) {
        return jpaRepository.findByDatasourceIdAndExternalId(datasourceId, externalId)
                .map(mapper::toDomain);
    }

    @Override
    public List<WorkItemSource> findByDatasourceIdAndExternalIdIn(UUID datasourceId, java.util.Collection<String> externalIds) {
        if (externalIds == null || externalIds.isEmpty()) {
            return List.of();
        }
        return mapper.toDomainList(jpaRepository.findByDatasourceIdAndExternalIdIn(datasourceId, externalIds));
    }

    @Override
    public List<WorkItemSource> findByDatasourceId(UUID datasourceId) {
        return jpaRepository.findByDatasourceId(datasourceId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Iterable<WorkItemSource> findDirtyItemsByDatasource(UUID datasourceId) {
        return StreamSupport.stream(jpaRepository.findDirtyItemsByDatasource(datasourceId).spliterator(), false)
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void markAllClean(List<UUID> ids) {
        jpaRepository.markAllClean(ids);
    }

    @Override
    public Optional<Instant> findLatestSourceUpdate(UUID datasourceId) {
        return jpaRepository.findLatestSourceUpdate(datasourceId);
    }
}
