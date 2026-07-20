package com.bemacro.access.application.service;

import com.bemacro.access.application.port.input.AuthorizationService;
import com.bemacro.access.application.port.output.AccessRoleAssignmentRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.domain.exception.AccessErrorCode;
import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.UnauthorizedException;
import com.bemacro.identity.model.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleAssignmentService {

    private static final String CAP_ASSIGNMENT_VIEW = "access.assignment.view";
    private static final String CAP_ASSIGNMENT_MANAGE = "access.assignment.manage";
    private static final String MODULE_TYPE = "access";

    private final AccessRoleAssignmentRepository assignmentRepository;
    private final AccessRoleRepository roleRepository;
    private final AuthorizationService authorizationService;
    private final CurrentUserProvider currentUserProvider;

    public RoleAssignment assign(UUID roleId, String principalType, UUID principalId,
                                  String scopeType, UUID scopeId, UUID grantedBy) {
        Role role = Assert.requirePresent(roleRepository.findById(roleId),
                AccessErrorCode.ROLE_NOT_FOUND, "access.error.roleNotFound");
        // See RoleService.create for why this re-checks against the assigned role's
        // real org instead of relying solely on the @RequirePermission aspect's scope.
        requireCapabilityInOrg(CAP_ASSIGNMENT_MANAGE, role.getOrganizationId());

        List<RoleAssignment> existing = assignmentRepository.findByPrincipal(principalType, principalId).stream()
                .filter(a -> a.getRoleId().equals(roleId)
                        && a.getScopeType().equals(scopeType)
                        && Objects.equals(a.getScopeId(), scopeId))
                .toList();
        Assert.isTrue(existing.isEmpty(), AccessErrorCode.DUPLICATE_ASSIGNMENT,
                "access.error.duplicateAssignment");
        RoleAssignment assignment = new RoleAssignment();
        assignment.setRoleId(roleId);
        assignment.setPrincipalType(principalType);
        assignment.setPrincipalId(principalId);
        assignment.setScopeType(scopeType);
        assignment.setScopeId(scopeId);
        assignment.setGrantedBy(grantedBy);
        assignment.setGrantedAt(Instant.now());
        return assignmentRepository.save(assignment);
    }

    @Transactional(readOnly = true)
    public RoleAssignment findById(UUID id) {
        RoleAssignment assignment = Assert.requirePresent(assignmentRepository.findById(id),
                AccessErrorCode.ROLE_ASSIGNMENT_NOT_FOUND, "access.error.roleAssignmentNotFound");
        requireCapabilityInOrg(CAP_ASSIGNMENT_VIEW, resolveRoleOrgId(assignment.getRoleId()));
        return assignment;
    }

    @Transactional(readOnly = true)
    public List<RoleAssignment> findByPrincipal(String principalType, UUID principalId) {
        return assignmentRepository.findByPrincipal(principalType, principalId);
    }

    @Transactional(readOnly = true)
    public List<RoleAssignment> findByScope(String scopeType, UUID scopeId) {
        return assignmentRepository.findByScope(scopeType, scopeId);
    }

    public void unassign(UUID id) {
        RoleAssignment assignment = findById(id);
        requireCapabilityInOrg(CAP_ASSIGNMENT_MANAGE, resolveRoleOrgId(assignment.getRoleId()));
        roleRepository.findById(assignment.getRoleId()).ifPresent(role -> {
            if (role.isSystemRole()) {
                long remainingSystemAssignments = assignmentRepository.findByRoleId(role.getId()).stream()
                        .filter(a -> !a.getId().equals(id))
                        .count();
                if (remainingSystemAssignments == 0) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "access.error.lastSystemAdmin");
                }
            }
        });
        assignmentRepository.deleteById(id);
    }

    private UUID resolveRoleOrgId(UUID roleId) {
        return Assert.requirePresent(roleRepository.findById(roleId),
                AccessErrorCode.ROLE_NOT_FOUND, "access.error.roleNotFound").getOrganizationId();
    }

    private void requireCapabilityInOrg(String capabilityKey, UUID organizationId) {
        UUID userId = currentUserProvider.getCurrentUser()
                .orElseThrow(() -> new UnauthorizedException("error.authenticationRequired"))
                .getId();
        authorizationService.require(capabilityKey, userId, organizationId, null, MODULE_TYPE);
    }
}
