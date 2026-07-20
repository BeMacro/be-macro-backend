package com.bemacro.access.application.service;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.enums.RoleStatus;
import com.bemacro.access.domain.exception.AccessErrorCode;
import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ConflictException;
import com.bemacro.exception.UnauthorizedException;
import com.bemacro.identity.model.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleService {

    private static final String CAP_ROLE_VIEW = "access.role.view";
    private static final String CAP_ROLE_MANAGE = "access.role.manage";
    private static final String MODULE_TYPE = "access";

    private final AccessRoleRepository roleRepository;
    private final AccessCapabilityRepository capabilityRepository;
    private final AstValidator astValidator;
    private final AuthorizationService authorizationService;
    private final CurrentUserProvider currentUserProvider;

    public Role create(String name, String description, UUID organizationId,
                       List<UUID> capabilityIds,
                       Integer hierarchyScopeMin, Integer hierarchyScopeMax,
                       VisibilityScope visibilityScope,
                       Set<ModuleScope> moduleScopes,
                       String conditionTree) {
        // The @RequirePermission aspect gate on the controller resolves its org scope
        // from the request path/X-Organization-Id header/active org — none of which is
        // guaranteed to be the organizationId this role is actually being created in.
        // Re-check the capability against the REAL target org from the request body so a
        // caller can't pass a manage-permitted org via header while creating the role
        // under a different org they don't actually have rights in.
        requireCapabilityInOrg(CAP_ROLE_MANAGE, organizationId);
        validateCapabilityIds(capabilityIds);
        astValidator.validate(conditionTree);
        Role role = new Role();
        role.setName(name);
        role.setDescription(description);
        role.setOrganizationId(organizationId);
        role.setSystemRole(false);
        role.setStatus(RoleStatus.ACTIVE);
        role.setHierarchyScopeMin(hierarchyScopeMin);
        role.setHierarchyScopeMax(hierarchyScopeMax);
        role.setVisibilityScope(visibilityScope);
        role.setModuleScopes(moduleScopes);
        role.setConditionTree(conditionTree);
        Role saved = saveWithDuplicateHandling(role);
        if (CollectionUtils.isNotEmpty(capabilityIds)) {
            roleRepository.setRoleCapabilities(saved.getId(), capabilityIds);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Role findById(UUID id) {
        Role role = Assert.requirePresent(roleRepository.findById(id), AccessErrorCode.ROLE_NOT_FOUND, "access.error.roleNotFound");
        // IDOR guard: the controller-level capability check may have passed using a
        // caller-supplied org (header/active org) unrelated to this specific role's
        // organization. Re-check against the role's actual organizationId so a user
        // can't view another organization's role by id-guessing.
        requireCapabilityInOrg(CAP_ROLE_VIEW, role.getOrganizationId());
        return role;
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
        requireCapabilityInOrg(CAP_ROLE_MANAGE, role.getOrganizationId());
        if (role.isSystemRole()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.systemRoleProtected");
        }
        validateCapabilityIds(capabilityIds);
        if (conditionTree != null) astValidator.validate(conditionTree);
        if (name != null) role.setName(name);
        if (description != null) role.setDescription(description);
        if (hierarchyScopeMin != null) role.setHierarchyScopeMin(hierarchyScopeMin);
        if (hierarchyScopeMax != null) role.setHierarchyScopeMax(hierarchyScopeMax);
        if (visibilityScope != null) role.setVisibilityScope(visibilityScope);
        if (moduleScopes != null) role.setModuleScopes(moduleScopes);
        if (conditionTree != null) role.setConditionTree(conditionTree);
        Role saved = saveWithDuplicateHandling(role);
        if (capabilityIds != null) {
            roleRepository.setRoleCapabilities(saved.getId(), capabilityIds);
        }
        return saved;
    }

    public void delete(UUID id) {
        Role role = findById(id);
        requireCapabilityInOrg(CAP_ROLE_MANAGE, role.getOrganizationId());
        Assert.isFalse(role.isSystemRole(), ErrorCode.BAD_REQUEST, "access.error.systemRoleProtected");
        roleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<UUID> getCapabilityIds(UUID roleId) {
        return roleRepository.findCapabilityIdsByRoleId(roleId);
    }

    private void validateCapabilityIds(List<UUID> capabilityIds) {
        if (CollectionUtils.isEmpty(capabilityIds)) return;
        Set<UUID> existingIds = capabilityRepository.findByIdIn(capabilityIds).stream()
                .map(Capability::getId)
                .collect(Collectors.toSet());
        for (UUID capId : capabilityIds) {
            if (!existingIds.contains(capId)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.capabilityNotFound");
            }
        }
    }

    private void requireCapabilityInOrg(String capabilityKey, UUID organizationId) {
        UUID userId = currentUserProvider.getCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("error.authenticationRequired"))
                .getId();
        authorizationService.require(capabilityKey, userId, organizationId, null, MODULE_TYPE);
    }

    private Role saveWithDuplicateHandling(Role role) {
        try {
            return roleRepository.save(role);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Role", "name", role.getName());
        }
    }
}
