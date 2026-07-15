package com.bemacro.access.application.port.output;

import com.bemacro.access.domain.entity.RoleAssignment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccessRoleAssignmentRepository {

    RoleAssignment save(RoleAssignment assignment);

    Optional<RoleAssignment> findById(UUID id);

    List<RoleAssignment> findByPrincipal(String principalType, UUID principalId);

    List<RoleAssignment> findByScope(String scopeType, UUID scopeId);

    List<RoleAssignment> findByRoleId(UUID roleId);

    void deleteById(UUID id);
}
