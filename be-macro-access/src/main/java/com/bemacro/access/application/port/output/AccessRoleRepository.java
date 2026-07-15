package com.bemacro.access.application.port.output;

import com.bemacro.access.domain.entity.Role;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccessRoleRepository {

    Role save(Role role);

    Optional<Role> findById(UUID id);

    List<Role> findByOrganizationId(UUID organizationId);

    List<Role> findSystemRoles();

    List<Role> findByOrganizationIdOrSystem(UUID organizationId);

    void deleteById(UUID id);

    void setRoleCapabilities(UUID roleId, List<UUID> capabilityIds);

    List<UUID> findCapabilityIdsByRoleId(UUID roleId);
}
