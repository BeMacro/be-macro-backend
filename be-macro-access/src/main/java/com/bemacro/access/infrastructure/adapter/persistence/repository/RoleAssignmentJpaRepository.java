package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleAssignmentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleAssignmentJpaRepository extends JpaRepository<RoleAssignmentJpaEntity, UUID> {

    List<RoleAssignmentJpaEntity> findByPrincipalTypeAndPrincipalId(String principalType, UUID principalId);

    List<RoleAssignmentJpaEntity> findByScopeTypeAndScopeId(String scopeType, UUID scopeId);

    List<RoleAssignmentJpaEntity> findByRoleId(UUID roleId);

    Optional<RoleAssignmentJpaEntity> findByRoleIdAndPrincipalTypeAndPrincipalIdAndScopeTypeAndScopeId(
            UUID roleId, String principalType, UUID principalId, String scopeType, UUID scopeId);
}
