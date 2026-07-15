package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.OrganizationSettingsRepository;
import com.bemacro.organization.domain.entity.OrganizationSettings;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationSettingsJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.OrganizationSettingsJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrganizationSettingsPersistenceAdapter implements OrganizationSettingsRepository {

    private final OrganizationSettingsJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;
    private final EntityManager entityManager;

    @Override
    public OrganizationSettings save(OrganizationSettings settings) {
        OrganizationSettingsJpaEntity entity = toJpaEntity(settings);
        return mapper.toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<OrganizationSettings> findByOrganizationId(UUID organizationId) {
        return jpaRepository.findByOrganizationId(organizationId).map(mapper::toDomain);
    }

    @Override
    public Optional<OrganizationSettings> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public void deleteByOrganizationId(UUID organizationId) {
        jpaRepository.deleteByOrganizationId(organizationId);
    }

    private OrganizationSettingsJpaEntity toJpaEntity(OrganizationSettings domain) {
        OrganizationSettingsJpaEntity entity = new OrganizationSettingsJpaEntity();
        entity.setId(domain.getId());
        if (domain.getOrganization() != null) {
            entity.setOrganization(entityManager.getReference(OrganizationJpaEntity.class, domain.getOrganization().getId()));
        }
        entity.setMaxHierarchyDepth(domain.getMaxHierarchyDepth());
        entity.setEnforceHierarchyOrder(domain.getEnforceHierarchyOrder());
        entity.setRequireRoleForTeamLead(domain.getRequireRoleForTeamLead());
        entity.setDefaultTeamLeadRoleName(domain.getDefaultTeamLeadRoleName());
        entity.setDefaultManagerRoleName(domain.getDefaultManagerRoleName());
        entity.setAllowCustomRoles(domain.getAllowCustomRoles());
        entity.setMaxCustomRoles(domain.getMaxCustomRoles());
        return entity;
    }
}