package com.bemacro.access.infrastructure.adapter.persistence.adapter;

import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleCapabilityJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleJpaEntity;
import com.bemacro.access.infrastructure.adapter.persistence.mapper.AccessDataAccessMapper;
import com.bemacro.access.infrastructure.adapter.persistence.repository.RoleCapabilityJpaRepository;
import com.bemacro.access.infrastructure.adapter.persistence.repository.RoleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RolePersistenceAdapter implements AccessRoleRepository {

    private final RoleJpaRepository jpaRepository;
    private final RoleCapabilityJpaRepository roleCapJpaRepository;
    private final AccessDataAccessMapper mapper;

    @Override
    public Role save(Role role) {
        RoleJpaEntity jpaEntity = mapper.toJpaEntity(role);
        // The domain entity carries no @Version; without copying the current DB version onto
        // the freshly-mapped (detached) entity, Hibernate can't tell an update from an insert
        // and rejects the save with "Detached entity ... uninitialized version value".
        if (role.getId() != null) {
            jpaRepository.findById(role.getId())
                    .ifPresent(existing -> jpaEntity.setVersion(existing.getVersion()));
        }
        return mapper.toDomain(jpaRepository.save(jpaEntity));
    }

    @Override
    public Optional<Role> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Role> findByOrganizationId(UUID organizationId) {
        return jpaRepository.findByOrganizationId(organizationId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Role> findSystemRoles() {
        return jpaRepository.findBySystemRoleTrue().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Role> findByOrganizationIdOrSystem(UUID organizationId) {
        return jpaRepository.findByOrganizationIdOrSystemRoleTrue(organizationId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public void setRoleCapabilities(UUID roleId, List<UUID> capabilityIds) {
        roleCapJpaRepository.deleteByRoleId(roleId);
        for (UUID capId : capabilityIds) {
            RoleCapabilityJpaEntity rc = new RoleCapabilityJpaEntity();
            rc.setRoleId(roleId);
            rc.setCapabilityId(capId);
            roleCapJpaRepository.save(rc);
        }
    }

    @Override
    public List<UUID> findCapabilityIdsByRoleId(UUID roleId) {
        return roleCapJpaRepository.findByRoleId(roleId).stream()
                .map(RoleCapabilityJpaEntity::getCapabilityId)
                .toList();
    }
}
