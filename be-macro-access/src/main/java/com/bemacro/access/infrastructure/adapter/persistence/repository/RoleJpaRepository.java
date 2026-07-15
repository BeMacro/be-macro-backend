package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleCapabilityJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RoleJpaRepository extends JpaRepository<RoleJpaEntity, UUID> {

    List<RoleJpaEntity> findByOrganizationId(UUID organizationId);

    List<RoleJpaEntity> findByOrganizationIdAndStatus(UUID organizationId, String status);

    List<RoleJpaEntity> findBySystemRoleTrue();

    List<RoleJpaEntity> findByOrganizationIdOrSystemRoleTrue(UUID organizationId);
}
