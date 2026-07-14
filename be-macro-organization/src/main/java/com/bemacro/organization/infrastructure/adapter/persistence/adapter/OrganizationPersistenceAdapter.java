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
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrganizationPersistenceAdapter implements OrganizationRepository {

    private final OrganizationJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;

    @Override
    public Organization save(Organization organization) {
        OrganizationJpaEntity jpaEntity = mapper.toJpaEntity(organization);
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
