package com.bemacro.datasource.infrastructure.adapter.persistence.adapter;

import com.bemacro.datasource.application.port.output.DatasourceDeletionAuditRepository;
import com.bemacro.datasource.domain.entity.DatasourceDeletionAudit;
import com.bemacro.datasource.infrastructure.adapter.persistence.mapper.DatasourceDeletionAuditDataAccessMapper;
import com.bemacro.datasource.infrastructure.adapter.persistence.repository.DatasourceDeletionAuditJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DatasourceDeletionAuditRepositoryAdapter implements DatasourceDeletionAuditRepository {

    private final DatasourceDeletionAuditJpaRepository jpaRepository;
    private final DatasourceDeletionAuditDataAccessMapper mapper;

    @Override
    public DatasourceDeletionAudit save(DatasourceDeletionAudit audit) {
        var jpaEntity = mapper.toJpaEntity(audit);
        var saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public List<DatasourceDeletionAudit> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }
}