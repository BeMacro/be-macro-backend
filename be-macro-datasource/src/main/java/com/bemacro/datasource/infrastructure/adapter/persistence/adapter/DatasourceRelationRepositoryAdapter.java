package com.bemacro.datasource.infrastructure.adapter.persistence.adapter;

import com.bemacro.datasource.application.port.output.DatasourceRelationRepository;
import com.bemacro.datasource.domain.entity.DatasourceRelation;
import com.bemacro.datasource.infrastructure.adapter.persistence.mapper.DatasourceRelationDataAccessMapper;
import com.bemacro.datasource.infrastructure.adapter.persistence.repository.DatasourceRelationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DatasourceRelationRepositoryAdapter implements DatasourceRelationRepository {

    private final DatasourceRelationJpaRepository jpaRepository;
    private final DatasourceRelationDataAccessMapper mapper;

    @Override
    public List<DatasourceRelation> findAllByDatasourceId(UUID datasourceId) {
        return jpaRepository.findAllByDatasourceId(datasourceId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public DatasourceRelation save(DatasourceRelation relation) {
        var jpaEntity = mapper.toJpaEntity(relation);
        var saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public void deleteByDatasourceId(UUID datasourceId) {
        jpaRepository.deleteAllByDatasourceId(datasourceId);
    }
}