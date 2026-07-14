package com.bemacro.datasource.infrastructure.adapter.persistence.adapter;

import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.infrastructure.adapter.persistence.mapper.DatasourceDataAccessMapper;
import com.bemacro.datasource.infrastructure.adapter.persistence.repository.DatasourceJpaRepository;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DatasourceRepositoryAdapter implements DatasourceRepository {

    private final DatasourceJpaRepository jpaRepository;
    private final DatasourceDataAccessMapper mapper;

    @Override
    public Optional<Datasource> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Datasource save(Datasource datasource) {
        var jpaEntity = mapper.toJpaEntity(datasource);
        var saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public List<Datasource> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public void delete(Datasource datasource) {
        var jpaEntity = mapper.toJpaEntity(datasource);
        jpaRepository.delete(jpaEntity);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsByName(String name) {
        return jpaRepository.existsByName(name);
    }

    @Override
    public List<Datasource> findAllByStatus(DatasourceStatus status) {
        return jpaRepository.findAllByStatus(status).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Datasource> findAllByScmTypeIn(Collection<SCMType> scmTypes) {
        return jpaRepository.findAllByScmTypeIn(scmTypes).stream().map(mapper::toDomain).toList();
    }
}