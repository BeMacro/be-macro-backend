package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationMembershipJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationMembershipJpaRepository extends JpaRepository<OrganizationMembershipJpaEntity, UUID> {

    List<OrganizationMembershipJpaEntity> findByOrganizationId(UUID organizationId);

    List<OrganizationMembershipJpaEntity> findByUserId(UUID userId);

    Optional<OrganizationMembershipJpaEntity> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);
}
