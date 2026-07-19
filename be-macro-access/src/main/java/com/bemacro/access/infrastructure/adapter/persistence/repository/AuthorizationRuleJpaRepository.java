package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.AuthorizationRuleJpaEntity;
import com.bemacro.common.enums.EntityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuthorizationRuleJpaRepository extends JpaRepository<AuthorizationRuleJpaEntity, UUID> {

    List<AuthorizationRuleJpaEntity> findByPolicySetId(UUID policySetId);

    List<AuthorizationRuleJpaEntity> findByPolicySetIdAndStatus(UUID policySetId, EntityStatus status);
}
