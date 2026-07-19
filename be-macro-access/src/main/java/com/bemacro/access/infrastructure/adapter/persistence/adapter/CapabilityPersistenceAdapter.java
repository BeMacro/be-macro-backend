package com.bemacro.access.infrastructure.adapter.persistence.adapter;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.infrastructure.adapter.persistence.entity.CapabilityJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.mapper.AccessDataAccessMapper;
import com.bemacro.access.infrastructure.adapter.persistence.repository.CapabilityJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CapabilityPersistenceAdapter implements AccessCapabilityRepository {

    private final CapabilityJpaRepository jpaRepository;
    private final AccessDataAccessMapper mapper;

    @Override
    public List<Capability> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Capability> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Capability> findByIdIn(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return jpaRepository.findAllById(ids).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Capability> findByKey(String key) {
        return jpaRepository.findByKey(key).map(mapper::toDomain);
    }

    @Override
    public void backfillMissingVersions() {
        jpaRepository.backfillMissingVersions();
    }

    @Override
    public Capability save(Capability capability) {
        CapabilityJpaEntity jpaEntity = capability.getId() != null
            ? jpaRepository.getReferenceById(capability.getId())
            : new CapabilityJpaEntity();
        mapper.updateJpaEntityFromDomain(capability, jpaEntity);
        return mapper.toDomain(jpaRepository.save(jpaEntity));
    }
}
