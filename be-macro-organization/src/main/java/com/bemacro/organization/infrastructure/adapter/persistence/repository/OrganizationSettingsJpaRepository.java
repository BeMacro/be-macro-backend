package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationSettingsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationSettingsJpaRepository extends JpaRepository<OrganizationSettingsJpaEntity, UUID> {

    Optional<OrganizationSettingsJpaEntity> findByOrganizationId(UUID organizationId);

    void deleteByOrganizationId(UUID organizationId);
}