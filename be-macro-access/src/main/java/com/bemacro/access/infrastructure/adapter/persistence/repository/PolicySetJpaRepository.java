package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.AuthorizationPolicySetJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PolicySetJpaRepository extends JpaRepository<AuthorizationPolicySetJpaEntity, UUID> {

    List<AuthorizationPolicySetJpaEntity> findByOrganizationId(UUID organizationId);
}
