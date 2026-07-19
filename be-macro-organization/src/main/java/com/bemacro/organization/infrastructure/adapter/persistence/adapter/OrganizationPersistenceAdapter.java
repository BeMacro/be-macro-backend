package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.OrganizationRepository;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationLevelJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.OrganizationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrganizationPersistenceAdapter implements OrganizationRepository {

    private final OrganizationJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;

    @Override
    public Organization save(Organization organization) {
        OrganizationJpaEntity jpaEntity = mapper.toJpaEntity(organization);
        // The domain entity (and its levels) carry no @Version; without copying the current DB
        // version onto the freshly-mapped (detached) graph, Hibernate can't tell an update from
        // an insert and rejects the save with a stale/uninitialized version error.
        if (organization.getId() != null) {
            jpaRepository.findById(organization.getId()).ifPresent(existing -> {
                jpaEntity.setVersion(existing.getVersion());
                Map<UUID, Long> levelVersionsById = existing.getLevels().stream()
                        .collect(Collectors.toMap(OrganizationLevelJpaEntity::getId, OrganizationLevelJpaEntity::getVersion));
                if (jpaEntity.getLevels() != null) {
                    for (OrganizationLevelJpaEntity level : jpaEntity.getLevels()) {
                        if (level.getId() != null) {
                            level.setVersion(levelVersionsById.get(level.getId()));
                        }
                    }
                }
            });
        }
        if (jpaEntity.getLevels() != null) {
            for (OrganizationLevelJpaEntity level : jpaEntity.getLevels()) {
                level.setOrganization(jpaEntity);
            }
        }
        OrganizationJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Organization> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Organization> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
