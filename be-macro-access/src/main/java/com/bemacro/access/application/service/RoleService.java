package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.exception.AccessErrorCode;
import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleService {

    private final AccessRoleRepository roleRepository;
    private final AccessCapabilityRepository capabilityRepository;

    public Role create(String name, String description, UUID organizationId,
                       List<UUID> capabilityIds,
                       Integer hierarchyScopeMin, Integer hierarchyScopeMax,
                       VisibilityScope visibilityScope,
                       Set<ModuleScope> moduleScopes,
                       String conditionTree) {
        Role role = new Role();
        role.setName(name);
        role.setDescription(description);
        role.setOrganizationId(organizationId);
        role.setSystemRole(false);
        role.setStatus("ACTIVE");
        role.setHierarchyScopeMin(hierarchyScopeMin);
        role.setHierarchyScopeMax(hierarchyScopeMax);
        role.setVisibilityScope(visibilityScope);
        role.setModuleScopes(moduleScopes);
        role.setConditionTree(conditionTree);
        Role saved = roleRepository.save(role);
        if (capabilityIds != null && !capabilityIds.isEmpty()) {
            roleRepository.setRoleCapabilities(saved.getId(), capabilityIds);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Role findById(UUID id) {
        return Assert.requirePresent(roleRepository.findById(id), AccessErrorCode.ROLE_NOT_FOUND, "access.error.roleNotFound");
    }

    @Transactional(readOnly = true)
    public List<Role> findByOrganizationId(UUID organizationId) {
        return roleRepository.findByOrganizationId(organizationId);
    }

    @Transactional(readOnly = true)
    public List<Role> findAvailableForOrg(UUID organizationId) {
        return roleRepository.findByOrganizationIdOrSystem(organizationId);
    }

    public Role update(UUID id, String name, String description, List<UUID> capabilityIds,
                       Integer hierarchyScopeMin, Integer hierarchyScopeMax,
                       VisibilityScope visibilityScope,
                       Set<ModuleScope> moduleScopes,
                       String conditionTree) {
        Role role = findById(id);
        if (role.isSystemRole()) {
            throw new com.bemacro.exception.BusinessException(com.bemacro.exception.ErrorCode.BAD_REQUEST, "access.error.systemRoleProtected");
        }
        if (name != null) role.setName(name);
        if (description != null) role.setDescription(description);
        if (hierarchyScopeMin != null) role.setHierarchyScopeMin(hierarchyScopeMin);
        if (hierarchyScopeMax != null) role.setHierarchyScopeMax(hierarchyScopeMax);
        if (visibilityScope != null) role.setVisibilityScope(visibilityScope);
        if (moduleScopes != null) role.setModuleScopes(moduleScopes);
        if (conditionTree != null) role.setConditionTree(conditionTree);
        Role saved = roleRepository.save(role);
        if (capabilityIds != null) {
            roleRepository.setRoleCapabilities(saved.getId(), capabilityIds);
        }
        return saved;
    }

    public void delete(UUID id) {
        Role role = findById(id);
        Assert.isFalse(role.isSystemRole(), ErrorCode.BAD_REQUEST, "access.error.systemRoleProtected");
        roleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<UUID> getCapabilityIds(UUID roleId) {
        return roleRepository.findCapabilityIdsByRoleId(roleId);
    }
}
