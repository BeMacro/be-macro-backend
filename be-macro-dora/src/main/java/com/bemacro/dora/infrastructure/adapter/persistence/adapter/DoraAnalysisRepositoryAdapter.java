package com.bemacro.dora.infrastructure.adapter.persistence.adapter;

import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DoraAnalysisDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraAnalysisJpaRepository;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DoraAnalysisRepositoryAdapter implements DoraAnalysisRepository {

    private final DoraAnalysisJpaRepository jpaRepository;
    private final DoraAnalysisDataAccessMapper mapper;

    @Override
    public DoraAnalysis save(DoraAnalysis analysis) {
        var jpa = mapper.toJpaEntity(analysis);
        // DoraAnalysis (domain) carries no @Version field, so the freshly-mapped JPA
        // entity always has version=null. For an existing row, Spring Data's isNew()
        // check on a @Version'd entity is version-nullness-based (ignores the id) — a
        // null version makes it look "new" and Hibernate would try to INSERT a row
        // that already exists (or reject the merge outright). Copy the current DB
        // version across so updates are recognized as updates. Same pattern already
        // used by TeamPersistenceAdapter/OrganizationPersistenceAdapter/etc.
        if (analysis.getId() != null) {
            jpaRepository.findById(analysis.getId())
                    .ifPresent(existing -> jpa.setVersion(existing.getVersion()));
        }
        var saved = jpaRepository.save(jpa);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<DoraAnalysis> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<DoraAnalysis> findAll() {
        return mapper.toDomainList(jpaRepository.findAll());
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public List<DoraAnalysis> findReadyForSync(Instant now) {
        return mapper.toDomainList(jpaRepository.findReadyForSync(now));
    }

    @Override
    public List<DoraAnalysis> findByStatus(DoraAnalysisStatus status) {
        return mapper.toDomainList(jpaRepository.findByStatus(status));
    }

    @Override
    public List<DoraAnalysis> findStaleRunning(Instant staleThreshold) {
        return mapper.toDomainList(jpaRepository.findStaleRunning(staleThreshold));
    }
}
